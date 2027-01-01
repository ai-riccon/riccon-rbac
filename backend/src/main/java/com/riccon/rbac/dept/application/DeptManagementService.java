package com.riccon.rbac.dept.application;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riccon.rbac.audit.api.AuditConstants;
import com.riccon.rbac.dept.domain.DeptError;
import com.riccon.rbac.dept.domain.DeptNode;
import com.riccon.rbac.dept.domain.DeptNodeRepository;
import com.riccon.rbac.dept.domain.DeptRuleException;
import com.riccon.rbac.dept.domain.DeptTree;
import com.riccon.rbac.dept.domain.DeptTreeNode;
import com.riccon.rbac.platform.application.IdempotencyResult;
import com.riccon.rbac.platform.application.IdempotencyService;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.platform.domain.BusinessException;
import com.riccon.rbac.role.api.DeptDataScopeReferenceApi;
import com.riccon.rbac.user.api.DeptUserQueryApi;

/**
 * 部门管理应用服务：编排部门树查询、新增、编辑与删除用例，执行幂等、事务内成功审计与失败审计。
 */
@Service
public class DeptManagementService {

    private static final Logger LOGGER = LoggerFactory.getLogger(DeptManagementService.class);
    private static final int LOCK_RETRY_MAX_ATTEMPTS = 3;
    private static final long LOCK_RETRY_BASE_MILLIS = 20L;
    private static final String INTERFACE_CREATE = "IF-DEPT-02";
    private static final String INTERFACE_UPDATE = "IF-DEPT-03";
    private static final String INTERFACE_DELETE = "IF-DEPT-04";
    private static final int MAX_DEPT_NAME_LENGTH = 64;
    private static final int MAX_REMARK_LENGTH = 500;
    private static final ZoneOffset BUSINESS_ZONE_OFFSET = ZoneOffset.ofHours(8);
    private static final DateTimeFormatter CREATE_TIME_FORMATTER = DateTimeFormatter.ISO_OFFSET_DATE_TIME;
    private static final Pattern PARENT_ID_PATTERN = Pattern.compile("^(0|[1-9][0-9]*)$");
    private static final Pattern DEPT_ID_PATTERN = Pattern.compile("^[1-9][0-9]*$");
    private static final Pattern VERSION_TEXT_PATTERN = Pattern.compile("^[0-9]+$");

    private final DeptNodeRepository deptNodeRepository;
    private final DeptUserQueryApi deptUserQueryApi;
    private final DeptDataScopeReferenceApi deptDataScopeReferenceApi;
    private final IdempotencyService idempotencyService;
    private final DeptAuditLogger auditLogger;
    private final Clock clock;

    public DeptManagementService(
            DeptNodeRepository deptNodeRepository,
            DeptUserQueryApi deptUserQueryApi,
            DeptDataScopeReferenceApi deptDataScopeReferenceApi,
            IdempotencyService idempotencyService,
            DeptAuditLogger auditLogger,
            Clock clock) {
        this.deptNodeRepository = deptNodeRepository;
        this.deptUserQueryApi = deptUserQueryApi;
        this.deptDataScopeReferenceApi = deptDataScopeReferenceApi;
        this.idempotencyService = idempotencyService;
        this.auditLogger = auditLogger;
        this.clock = clock;
    }

    /**
     * 查询部门树：在只读事务中一次加载全部未删除部门并内存构树、同级排序。
     *
     * @return 部门树视图
     */
    @Transactional(readOnly = true)
    public DeptTreeView getDeptTree() {
        DeptTree tree = new DeptTree(deptNodeRepository.findAllActive());
        List<DeptTreeNodeView> depts = tree.buildTree().stream().map(this::toView).toList();
        return new DeptTreeView(depts);
    }

    /**
     * 新增部门（IF-DEPT-02）：校验参数并按幂等键执行；成功审计随业务事务提交，失败审计独立事务记录。
     *
     * @param operator 操作人认证上下文
     * @param sourceIp 来源地址
     * @param parentIdText 上级部门标识文本
     * @param deptName 部门名称
     * @param displayOrder 显示顺序
     * @param remark 备注（可空）
     * @param idempotencyKey 幂等键
     * @return 新部门标识与初始版本及是否重放
     */
    public IdempotencyResult<DeptIdVersionView> createDept(
            AuthContext operator,
            String sourceIp,
            String parentIdText,
            String deptName,
            Integer displayOrder,
            String remark,
            String idempotencyKey) {
        String targetName = deptName == null ? "" : deptName;
        try {
            long parentId = parseParentId(parentIdText);
            validateDeptName(deptName);
            if (displayOrder == null) {
                throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
            }
            String normalizedRemark = normalizeRemark(remark);
            Map<String, Object> fingerprint = new LinkedHashMap<>();
            fingerprint.put("parentId", parentIdText);
            fingerprint.put("deptName", deptName);
            fingerprint.put("displayOrder", displayOrder);
            fingerprint.put("remark", normalizedRemark);
            return executeWithLockRetry(INTERFACE_CREATE, () -> idempotencyService.execute(
                    INTERFACE_CREATE,
                    idempotencyKey,
                    operator.userId(),
                    fingerprint,
                    DeptIdVersionView.class,
                    () -> executeCreate(
                            operator, sourceIp, parentId, deptName, displayOrder, normalizedRemark)));
        } catch (RuntimeException exception) {
            RuntimeException propagated = translateDomainException(exception);
            auditLogger.recordFailure(
                    operator,
                    sourceIp,
                    AuditConstants.OPERATION_CREATE,
                    "",
                    targetName,
                    failureReason(propagated));
            throw propagated;
        }
    }

    private DeptIdVersionView executeCreate(
            AuthContext operator,
            String sourceIp,
            long parentId,
            String deptName,
            int displayOrder,
            String remark) {
        LocalDateTime now = now();
        // 锁定根部门锚点行并当前读部门节点快照，串行化部门树结构变更并避免旧快照破坏跨行层级不变量。
        deptNodeRepository.lockRootForUpdate();
        DeptTree tree = new DeptTree(deptNodeRepository.findAllActiveForUpdate());
        tree.validateCreate(parentId, deptName, displayOrder);
        DeptNode draft = new DeptNode(0L, parentId, deptName, displayOrder, remark, false, 0, now);
        long deptId;
        try {
            deptId = deptNodeRepository.insert(draft);
        } catch (DuplicateKeyException exception) {
            throw new DeptRuleException(DeptError.DUPLICATE_SIBLING_NAME);
        }
        DeptNode created = new DeptNode(deptId, parentId, deptName, displayOrder, remark, false, 0, now);
        auditLogger.recordSuccess(
                operator,
                sourceIp,
                AuditConstants.OPERATION_CREATE,
                deptId,
                deptName,
                Map.of(),
                auditLogger.snapshot(created));
        return new DeptIdVersionView(String.valueOf(deptId), 0);
    }

    /**
     * 编辑部门（IF-DEPT-03）：校验名称、上级、显示顺序与层级不变量，按 version 乐观锁更新。
     *
     * @param operator 操作人认证上下文
     * @param sourceIp 来源地址
     * @param deptIdText 目标部门标识文本
     * @param parentIdText 目标上级部门标识文本
     * @param deptName 目标部门名称
     * @param displayOrder 目标显示顺序
     * @param remark 目标备注（可空）
     * @param version 请求乐观锁版本号
     * @param idempotencyKey 幂等键
     * @return 部门标识与更新后版本及是否重放
     */
    public IdempotencyResult<DeptIdVersionView> updateDept(
            AuthContext operator,
            String sourceIp,
            String deptIdText,
            String parentIdText,
            String deptName,
            Integer displayOrder,
            String remark,
            Integer version,
            String idempotencyKey) {
        String targetId = deptIdText == null ? "" : deptIdText;
        String targetName = deptName == null ? "" : deptName;
        try {
            long deptId = parseDeptId(deptIdText);
            long parentId = parseParentId(parentIdText);
            validateDeptName(deptName);
            if (displayOrder == null) {
                throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
            }
            int expectedVersion = requireVersion(version);
            String normalizedRemark = normalizeRemark(remark);
            Map<String, Object> fingerprint = new LinkedHashMap<>();
            fingerprint.put("deptId", deptIdText);
            fingerprint.put("parentId", parentIdText);
            fingerprint.put("deptName", deptName);
            fingerprint.put("displayOrder", displayOrder);
            fingerprint.put("remark", normalizedRemark);
            fingerprint.put("version", expectedVersion);
            return executeWithLockRetry(INTERFACE_UPDATE, () -> idempotencyService.execute(
                    INTERFACE_UPDATE,
                    idempotencyKey,
                    operator.userId(),
                    fingerprint,
                    DeptIdVersionView.class,
                    () -> executeUpdate(
                            operator, sourceIp, deptId, parentId, deptName, displayOrder,
                            normalizedRemark, expectedVersion)));
        } catch (RuntimeException exception) {
            RuntimeException propagated = translateDomainException(exception);
            auditLogger.recordFailure(
                    operator,
                    sourceIp,
                    AuditConstants.OPERATION_UPDATE,
                    targetId,
                    targetName,
                    failureReason(propagated));
            throw propagated;
        }
    }

    private DeptIdVersionView executeUpdate(
            AuthContext operator,
            String sourceIp,
            long deptId,
            long parentId,
            String deptName,
            int displayOrder,
            String remark,
            int expectedVersion) {
        LocalDateTime now = now();
        // 锁定根部门锚点行并当前读部门节点快照，串行化部门树结构变更，避免并发移动形成环。
        deptNodeRepository.lockRootForUpdate();
        DeptTree tree = new DeptTree(deptNodeRepository.findAllActiveForUpdate());
        DeptNode existing = tree.find(deptId)
                .orElseThrow(() -> new BusinessException(ApiErrorCode.COMMON_NOT_FOUND));
        tree.validateUpdate(existing, parentId, deptName, displayOrder);
        boolean updated;
        try {
            updated = deptNodeRepository.updateInfo(
                    deptId, expectedVersion, parentId, deptName, displayOrder, remark, now);
        } catch (DuplicateKeyException exception) {
            throw new DeptRuleException(DeptError.DUPLICATE_SIBLING_NAME);
        }
        if (!updated) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        int newVersion = existing.version() + 1;
        DeptNode updatedNode = new DeptNode(
                deptId, parentId, deptName, displayOrder, remark, existing.root(), newVersion, existing.createTime());
        auditLogger.recordSuccess(
                operator,
                sourceIp,
                AuditConstants.OPERATION_UPDATE,
                deptId,
                existing.deptName(),
                auditLogger.snapshot(existing),
                auditLogger.snapshot(updatedNode));
        return new DeptIdVersionView(String.valueOf(deptId), newVersion);
    }

    /**
     * 删除部门（IF-DEPT-04）：校验根部门、下级部门、归属用户（IF-USER-11）与角色数据范围引用（IF-ROLE-14）保护，
     * 按 version 乐观锁逻辑删除并写审计；校验与逻辑删除处于同一本地事务。
     *
     * @param operator 操作人认证上下文
     * @param sourceIp 来源地址
     * @param deptIdText 目标部门标识文本
     * @param versionText 查询参数 version 文本
     * @param idempotencyKey 幂等键
     * @return 幂等结果，成功 data 为空
     */
    public IdempotencyResult<Void> deleteDept(
            AuthContext operator,
            String sourceIp,
            String deptIdText,
            String versionText,
            String idempotencyKey) {
        String targetId = deptIdText == null ? "" : deptIdText;
        String[] targetName = {""};
        try {
            long deptId = parseDeptId(deptIdText);
            int expectedVersion = parseVersionText(versionText);
            Map<String, Object> fingerprint = new LinkedHashMap<>();
            fingerprint.put("deptId", deptIdText);
            fingerprint.put("version", expectedVersion);
            return executeWithLockRetry(INTERFACE_DELETE, () -> idempotencyService.execute(
                    INTERFACE_DELETE,
                    idempotencyKey,
                    operator.userId(),
                    fingerprint,
                    Void.class,
                    () -> {
                        executeDelete(operator, sourceIp, deptId, expectedVersion, targetName);
                        return null;
                    }));
        } catch (RuntimeException exception) {
            RuntimeException propagated = translateDomainException(exception);
            auditLogger.recordFailure(
                    operator,
                    sourceIp,
                    AuditConstants.OPERATION_DELETE,
                    targetId,
                    targetName[0],
                    failureReason(propagated));
            throw propagated;
        }
    }

    private void executeDelete(
            AuthContext operator,
            String sourceIp,
            long deptId,
            int expectedVersion,
            String[] targetName) {
        LocalDateTime now = now();
        // 锁定根部门锚点行并当前读部门节点快照，避免删除上级与新增下级并发产生孤儿节点。
        deptNodeRepository.lockRootForUpdate();
        DeptTree tree = new DeptTree(deptNodeRepository.findAllActiveForUpdate());
        DeptNode existing = tree.find(deptId)
                .orElseThrow(() -> new BusinessException(ApiErrorCode.COMMON_NOT_FOUND));
        targetName[0] = existing.deptName();
        tree.validateDelete(existing);
        if (deptUserQueryApi.existsActiveUserByDeptId(deptId)) {
            throw new DeptRuleException(DeptError.USERS_EXIST);
        }
        if (deptDataScopeReferenceApi.existsActiveReferenceByDeptId(deptId)) {
            throw new DeptRuleException(DeptError.ROLE_DATA_SCOPE_REFERENCED);
        }
        boolean deleted = deptNodeRepository.logicalDelete(deptId, expectedVersion, now);
        if (!deleted) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        Map<String, Object> changeAfter = new LinkedHashMap<>();
        changeAfter.put("deptId", String.valueOf(deptId));
        changeAfter.put("isDeleted", true);
        changeAfter.put("deleteToken", String.valueOf(deptId));
        auditLogger.recordSuccess(
                operator,
                sourceIp,
                AuditConstants.OPERATION_DELETE,
                deptId,
                existing.deptName(),
                auditLogger.snapshot(existing),
                changeAfter);
    }

    private long parseParentId(String parentIdText) {
        if (parentIdText == null || !PARENT_ID_PATTERN.matcher(parentIdText).matches()) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        try {
            return Long.parseLong(parentIdText);
        } catch (NumberFormatException exception) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
    }

    private long parseDeptId(String deptIdText) {
        if (deptIdText == null || !DEPT_ID_PATTERN.matcher(deptIdText).matches()) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        try {
            return Long.parseLong(deptIdText);
        } catch (NumberFormatException exception) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
    }

    private void validateDeptName(String deptName) {
        if (deptName == null || deptName.isBlank() || deptName.length() > MAX_DEPT_NAME_LENGTH) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
    }

    private String normalizeRemark(String remark) {
        if (remark == null) {
            return "";
        }
        if (remark.length() > MAX_REMARK_LENGTH) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        return remark;
    }

    private int requireVersion(Integer version) {
        if (version == null || version < 0) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        return version;
    }

    private int parseVersionText(String versionText) {
        if (versionText == null || !VERSION_TEXT_PATTERN.matcher(versionText).matches()) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        try {
            return Integer.parseInt(versionText);
        } catch (NumberFormatException exception) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
    }

    /**
     * 对数据库悲观锁冲突/死锁执行有限次数重试（最多 3 次、递增退避），重试复用同一幂等键且仅包裹事务回滚后的调用。
     */
    private <T> T executeWithLockRetry(String interfaceCode, Supplier<T> action) {
        for (int attempt = 1; ; attempt++) {
            try {
                return action.get();
            } catch (PessimisticLockingFailureException exception) {
                if (attempt >= LOCK_RETRY_MAX_ATTEMPTS) {
                    throw exception;
                }
                LOGGER.warn("部门树写操作遇到数据库锁冲突，准备重试 attempt={} interface={}", attempt, interfaceCode);
                sleepBeforeRetry(attempt, exception);
            }
        }
    }

    private void sleepBeforeRetry(int attempt, PessimisticLockingFailureException original) {
        try {
            Thread.sleep(LOCK_RETRY_BASE_MILLIS * attempt);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw original;
        }
    }

    private RuntimeException translateDomainException(RuntimeException exception) {
        if (exception instanceof DeptRuleException ruleException) {
            return new DeptOperationException(ruleException.getError());
        }
        return exception;
    }

    private String failureReason(RuntimeException exception) {
        if (exception instanceof DeptOperationException
                || exception instanceof DeptRuleException
                || exception instanceof BusinessException) {
            String message = exception.getMessage();
            return message == null || message.isBlank() ? "" : message;
        }
        return exception.getClass().getSimpleName();
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.MILLIS);
    }

    private DeptTreeNodeView toView(DeptTreeNode treeNode) {
        DeptNode node = treeNode.node();
        List<DeptTreeNodeView> children = treeNode.children().stream().map(this::toView).toList();
        return new DeptTreeNodeView(
                String.valueOf(node.id()),
                String.valueOf(node.parentId()),
                node.deptName(),
                node.displayOrder(),
                node.remark(),
                node.root(),
                node.version(),
                formatCreateTime(node.createTime()),
                children);
    }

    private String formatCreateTime(LocalDateTime createTime) {
        if (createTime == null) {
            return "";
        }
        return OffsetDateTime.of(createTime, BUSINESS_ZONE_OFFSET).format(CREATE_TIME_FORMATTER);
    }
}
