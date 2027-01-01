package com.riccon.rbac.role.application;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riccon.rbac.audit.api.AuditConstants;
import com.riccon.rbac.dept.api.DeptQueryApi;
import com.riccon.rbac.menu.api.MenuQueryApi;
import com.riccon.rbac.platform.application.IdempotencyResult;
import com.riccon.rbac.platform.application.IdempotencyService;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.platform.domain.BusinessException;
import com.riccon.rbac.role.domain.DataScopeType;
import com.riccon.rbac.role.domain.Role;
import com.riccon.rbac.role.domain.RoleEnableStatus;
import com.riccon.rbac.role.domain.RoleError;
import com.riccon.rbac.role.domain.RolePolicy;
import com.riccon.rbac.role.domain.RoleRepository;
import com.riccon.rbac.role.domain.RoleRuleException;
import com.riccon.rbac.user.api.UserRoleQueryApi;

/**
 * 角色生命周期应用服务：编排 API-RBAC-003-03 新增、04 编辑、07 启停与 08 删除，执行幂等、乐观锁与审计。
 */
@Service
public class RoleLifecycleService {

    private static final Logger LOGGER = LoggerFactory.getLogger(RoleLifecycleService.class);
    private static final int LOCK_RETRY_MAX_ATTEMPTS = 3;
    private static final long LOCK_RETRY_BASE_MILLIS = 20L;
    private static final String INTERFACE_CREATE = "IF-ROLE-03";
    private static final String INTERFACE_UPDATE = "IF-ROLE-04";
    private static final String INTERFACE_STATUS = "IF-ROLE-07";
    private static final String INTERFACE_DELETE = "IF-ROLE-08";

    private final RoleRepository roleRepository;
    private final UserRoleQueryApi userRoleQueryApi;
    private final MenuQueryApi menuQueryApi;
    private final DeptQueryApi deptQueryApi;
    private final IdempotencyService idempotencyService;
    private final RoleAuditLogger auditLogger;
    private final Clock clock;

    public RoleLifecycleService(
            RoleRepository roleRepository,
            UserRoleQueryApi userRoleQueryApi,
            MenuQueryApi menuQueryApi,
            DeptQueryApi deptQueryApi,
            IdempotencyService idempotencyService,
            RoleAuditLogger auditLogger,
            Clock clock) {
        this.roleRepository = roleRepository;
        this.userRoleQueryApi = userRoleQueryApi;
        this.menuQueryApi = menuQueryApi;
        this.deptQueryApi = deptQueryApi;
        this.idempotencyService = idempotencyService;
        this.auditLogger = auditLogger;
        this.clock = clock;
    }

    public IdempotencyResult<RoleIdVersionView> createRole(
            AuthContext operator,
            String sourceIp,
            String roleName,
            String roleCode,
            String enableStatusText,
            String dataScopeTypeText,
            List<String> customDeptIdsRaw,
            String remark,
            List<String> menuIdsRaw,
            String idempotencyKey) {
        String targetName = roleName == null ? "" : roleName;
        try {
            RoleRequestParser.validateRoleName(roleName);
            RoleRequestParser.validateRoleCode(roleCode);
            RoleEnableStatus enableStatus = RoleRequestParser.parseCreateStatus(enableStatusText);
            DataScopeType dataScopeType = RoleRequestParser.parseCreateDataScopeType(dataScopeTypeText);
            List<Long> deptIds = RoleRequestParser.parseDeptIds(customDeptIdsRaw);
            List<Long> menuIds = RoleRequestParser.parseMenuIds(menuIdsRaw, false);
            String normalizedRemark = RoleRequestParser.normalizeRemark(remark);
            Map<String, Object> fingerprint = new LinkedHashMap<>();
            fingerprint.put("roleName", roleName);
            fingerprint.put("roleCode", roleCode);
            fingerprint.put("enableStatus", enableStatus.label());
            fingerprint.put("dataScopeType", dataScopeType.label());
            fingerprint.put("customDeptIds", idStrings(deptIds));
            fingerprint.put("remark", normalizedRemark);
            fingerprint.put("menuIds", idStrings(menuIds));
            return executeWithLockRetry(INTERFACE_CREATE, () -> idempotencyService.execute(
                    INTERFACE_CREATE,
                    idempotencyKey,
                    operator.userId(),
                    fingerprint,
                    RoleIdVersionView.class,
                    () -> executeCreate(
                            operator, sourceIp, roleName, roleCode, enableStatus, dataScopeType,
                            deptIds, normalizedRemark, menuIds)));
        } catch (RuntimeException exception) {
            RuntimeException propagated = translate(exception);
            auditLogger.recordFailure(
                    operator, sourceIp, AuditConstants.OPERATION_CREATE, "", targetName,
                    failureReason(propagated));
            throw propagated;
        }
    }

    private RoleIdVersionView executeCreate(
            AuthContext operator,
            String sourceIp,
            String roleName,
            String roleCode,
            RoleEnableStatus enableStatus,
            DataScopeType dataScopeType,
            List<Long> deptIds,
            String remark,
            List<Long> menuIds) {
        if (roleRepository.existsActiveByName(roleName, null)) {
            throw new RoleRuleException(RoleError.ROLE_NAME_EXISTS);
        }
        if (roleRepository.existsActiveByCode(roleCode, null)) {
            throw new RoleRuleException(RoleError.ROLE_CODE_EXISTS);
        }
        List<Long> effectiveDeptIds = RoleRequestParser.validateDeptSelection(
                dataScopeType, deptIds, deptQueryApi);
        RoleRequestParser.validateAssignableMenus(menuIds, menuQueryApi);
        LocalDateTime now = now();
        Role draft = new Role(0L, roleName, roleCode, enableStatus, dataScopeType, remark, false, 0, now);
        long roleId;
        try {
            roleId = roleRepository.insert(draft);
        } catch (DuplicateKeyException exception) {
            throw translateDuplicateKey(exception);
        }
        roleRepository.replaceRoleMenus(roleId, menuIds, now);
        roleRepository.replaceDataScopeDepts(roleId, effectiveDeptIds, now);
        Role created = new Role(roleId, roleName, roleCode, enableStatus, dataScopeType, remark, false, 0, now);
        Map<String, Object> after = new LinkedHashMap<>(auditLogger.snapshot(created));
        after.put("customDeptIds", idStrings(effectiveDeptIds));
        after.put("menuIds", idStrings(menuIds));
        auditLogger.recordSuccess(
                operator, sourceIp, AuditConstants.OPERATION_CREATE, roleId, roleName, Map.of(), after);
        return new RoleIdVersionView(String.valueOf(roleId), 0);
    }

    public IdempotencyResult<RoleIdVersionView> updateRole(
            AuthContext operator,
            String sourceIp,
            String roleIdText,
            String roleName,
            String roleCode,
            String remark,
            Integer version,
            String idempotencyKey) {
        String targetId = roleIdText == null ? "" : roleIdText;
        String[] targetName = {roleName == null ? "" : roleName};
        try {
            long roleId = RoleRequestParser.parseRoleId(roleIdText);
            RoleRequestParser.validateRoleName(roleName);
            if (roleCode != null && roleCode.length() > 64) {
                throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
            }
            String normalizedRemark = RoleRequestParser.normalizeRemark(remark);
            int expectedVersion = RoleRequestParser.requireVersion(version);
            Map<String, Object> fingerprint = new LinkedHashMap<>();
            fingerprint.put("roleId", roleIdText);
            fingerprint.put("roleName", roleName);
            fingerprint.put("roleCode", roleCode);
            fingerprint.put("remark", normalizedRemark);
            fingerprint.put("version", expectedVersion);
            return executeWithLockRetry(INTERFACE_UPDATE, () -> idempotencyService.execute(
                    INTERFACE_UPDATE,
                    idempotencyKey,
                    operator.userId(),
                    fingerprint,
                    RoleIdVersionView.class,
                    () -> executeUpdate(
                            operator, sourceIp, roleId, roleName, roleCode, normalizedRemark,
                            expectedVersion, targetName)));
        } catch (RuntimeException exception) {
            RuntimeException propagated = translate(exception);
            auditLogger.recordFailure(
                    operator, sourceIp, AuditConstants.OPERATION_UPDATE, targetId, targetName[0],
                    failureReason(propagated));
            throw propagated;
        }
    }

    private RoleIdVersionView executeUpdate(
            AuthContext operator,
            String sourceIp,
            long roleId,
            String roleName,
            String roleCode,
            String remark,
            int expectedVersion,
            String[] targetName) {
        Role existing = roleRepository.findActiveById(roleId)
                .orElseThrow(() -> new BusinessException(ApiErrorCode.COMMON_NOT_FOUND));
        targetName[0] = existing.roleName();
        RolePolicy.validateEditable(existing);
        RolePolicy.validateRoleCodeUnchanged(existing, roleCode);
        if (roleRepository.existsActiveByName(roleName, existing.id())) {
            throw new RoleRuleException(RoleError.ROLE_NAME_EXISTS);
        }
        if (existing.version() != expectedVersion) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        LocalDateTime now = now();
        boolean updated;
        try {
            updated = roleRepository.updateInfo(roleId, expectedVersion, roleName, remark, now);
        } catch (DuplicateKeyException exception) {
            throw new RoleRuleException(RoleError.ROLE_NAME_EXISTS);
        }
        if (!updated) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        int newVersion = existing.version() + 1;
        Role updatedRole = new Role(
                roleId, roleName, existing.roleCode(), existing.enableStatus(), existing.dataScopeType(),
                remark, existing.builtin(), newVersion, existing.createTime());
        auditLogger.recordSuccess(
                operator, sourceIp, AuditConstants.OPERATION_UPDATE, roleId, existing.roleName(),
                auditLogger.snapshot(existing), auditLogger.snapshot(updatedRole));
        return new RoleIdVersionView(String.valueOf(roleId), newVersion);
    }

    public IdempotencyResult<RoleStatusView> updateRoleStatus(
            AuthContext operator,
            String sourceIp,
            String roleIdText,
            String enableStatusText,
            Integer version,
            String idempotencyKey) {
        String targetId = roleIdText == null ? "" : roleIdText;
        String[] targetName = {""};
        int operationType = statusOperationType(enableStatusText);
        try {
            long roleId = RoleRequestParser.parseRoleId(roleIdText);
            RoleEnableStatus targetStatus = RoleRequestParser.parseStatus(enableStatusText);
            int expectedVersion = RoleRequestParser.requireVersion(version);
            operationType = targetStatus == RoleEnableStatus.ENABLED
                    ? AuditConstants.OPERATION_ENABLE
                    : AuditConstants.OPERATION_DISABLE;
            Map<String, Object> fingerprint = new LinkedHashMap<>();
            fingerprint.put("roleId", roleIdText);
            fingerprint.put("enableStatus", targetStatus.label());
            fingerprint.put("version", expectedVersion);
            int auditOperationType = operationType;
            return executeWithLockRetry(INTERFACE_STATUS, () -> idempotencyService.execute(
                    INTERFACE_STATUS,
                    idempotencyKey,
                    operator.userId(),
                    fingerprint,
                    RoleStatusView.class,
                    () -> executeStatus(
                            operator, sourceIp, roleId, targetStatus, expectedVersion,
                            targetName, auditOperationType)));
        } catch (RuntimeException exception) {
            RuntimeException propagated = translate(exception);
            auditLogger.recordFailure(
                    operator, sourceIp, operationType, targetId, targetName[0],
                    failureReason(propagated));
            throw propagated;
        }
    }

    private RoleStatusView executeStatus(
            AuthContext operator,
            String sourceIp,
            long roleId,
            RoleEnableStatus targetStatus,
            int expectedVersion,
            String[] targetName,
            int operationType) {
        Role existing = roleRepository.findActiveById(roleId)
                .orElseThrow(() -> new BusinessException(ApiErrorCode.COMMON_NOT_FOUND));
        targetName[0] = existing.roleName();
        RolePolicy.validateStatusChange(existing, targetStatus);
        if (existing.version() != expectedVersion) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        Role updatedRole;
        if (existing.enableStatus() == targetStatus) {
            updatedRole = existing;
        } else {
            boolean updated = roleRepository.updateStatus(roleId, expectedVersion, targetStatus, now());
            if (!updated) {
                throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
            }
            updatedRole = new Role(
                    roleId, existing.roleName(), existing.roleCode(), targetStatus,
                    existing.dataScopeType(), existing.remark(), existing.builtin(),
                    existing.version() + 1, existing.createTime());
        }
        auditLogger.recordSuccess(
                operator, sourceIp, operationType, roleId, existing.roleName(),
                auditLogger.snapshot(existing), auditLogger.snapshot(updatedRole));
        return new RoleStatusView(String.valueOf(roleId), targetStatus.label(), updatedRole.version());
    }

    public IdempotencyResult<Void> deleteRole(
            AuthContext operator,
            String sourceIp,
            String roleIdText,
            String versionText,
            String idempotencyKey) {
        String targetId = roleIdText == null ? "" : roleIdText;
        String[] targetName = {""};
        try {
            long roleId = RoleRequestParser.parseRoleId(roleIdText);
            int expectedVersion = RoleRequestParser.parseVersionText(versionText);
            Map<String, Object> fingerprint = new LinkedHashMap<>();
            fingerprint.put("roleId", roleIdText);
            fingerprint.put("version", expectedVersion);
            return executeWithLockRetry(INTERFACE_DELETE, () -> idempotencyService.execute(
                    INTERFACE_DELETE,
                    idempotencyKey,
                    operator.userId(),
                    fingerprint,
                    Void.class,
                    () -> {
                        executeDelete(operator, sourceIp, roleId, expectedVersion, targetName);
                        return null;
                    }));
        } catch (RuntimeException exception) {
            RuntimeException propagated = translate(exception);
            auditLogger.recordFailure(
                    operator, sourceIp, AuditConstants.OPERATION_DELETE, targetId, targetName[0],
                    failureReason(propagated));
            throw propagated;
        }
    }

    private void executeDelete(
            AuthContext operator,
            String sourceIp,
            long roleId,
            int expectedVersion,
            String[] targetName) {
        Role existing = roleRepository.findActiveById(roleId)
                .orElseThrow(() -> new BusinessException(ApiErrorCode.COMMON_NOT_FOUND));
        targetName[0] = existing.roleName();
        if (existing.builtin()) {
            throw new RoleRuleException(RoleError.BUILTIN_ROLE_CANNOT_DELETE);
        }
        if (existing.version() != expectedVersion) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        boolean hasActiveUsers = userRoleQueryApi.existsActiveUserByRoleId(roleId);
        RolePolicy.validateDelete(existing, hasActiveUsers);
        List<Long> menuIds = roleRepository.findMenuIdsByRoleId(roleId);
        List<Long> deptIds = existing.dataScopeType() == DataScopeType.CUSTOM
                ? roleRepository.findCustomDeptIdsByRoleId(roleId)
                : List.of();
        LocalDateTime now = now();
        if (!roleRepository.logicalDelete(roleId, expectedVersion, now)) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        roleRepository.replaceRoleMenus(roleId, List.of(), now);
        roleRepository.replaceDataScopeDepts(roleId, List.of(), now);
        Map<String, Object> before = new LinkedHashMap<>(auditLogger.snapshot(existing));
        before.put("menuIds", idStrings(menuIds));
        before.put("customDeptIds", idStrings(deptIds));
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("roleId", String.valueOf(roleId));
        after.put("isDeleted", true);
        after.put("deleteToken", String.valueOf(roleId));
        auditLogger.recordSuccess(
                operator, sourceIp, AuditConstants.OPERATION_DELETE, roleId, existing.roleName(),
                before, after);
    }

    private RuntimeException translateDuplicateKey(DuplicateKeyException exception) {
        String message = exception.getMessage() == null ? "" : exception.getMessage();
        if (message.contains("uk_role_info_role_code_delete_token")) {
            return new RoleRuleException(RoleError.ROLE_CODE_EXISTS);
        }
        return new RoleRuleException(RoleError.ROLE_NAME_EXISTS);
    }

    private int statusOperationType(String statusText) {
        return RoleEnableStatus.parseLabel(statusText)
                .map(status -> status == RoleEnableStatus.ENABLED
                        ? AuditConstants.OPERATION_ENABLE
                        : AuditConstants.OPERATION_DISABLE)
                .orElse(AuditConstants.OPERATION_UPDATE);
    }

    /**
     * 对数据库锁等待/死锁执行有限次数重试（最多 3 次、递增退避），重试包裹事务回滚后的幂等调用。
     */
    private <T> T executeWithLockRetry(String interfaceCode, Supplier<T> action) {
        for (int attempt = 1; ; attempt++) {
            try {
                return action.get();
            } catch (PessimisticLockingFailureException exception) {
                if (attempt >= LOCK_RETRY_MAX_ATTEMPTS) {
                    throw exception;
                }
                LOGGER.warn("角色写操作遇到数据库锁冲突，准备重试 attempt={} interface={}", attempt, interfaceCode);
                try {
                    Thread.sleep(LOCK_RETRY_BASE_MILLIS * attempt);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw exception;
                }
            }
        }
    }

    private RuntimeException translate(RuntimeException exception) {
        if (exception instanceof RoleRuleException ruleException) {
            return new RoleOperationException(ruleException.getError());
        }
        return exception;
    }

    private String failureReason(RuntimeException exception) {
        if (exception instanceof RoleOperationException
                || exception instanceof RoleRuleException
                || exception instanceof BusinessException) {
            String message = exception.getMessage();
            return message == null || message.isBlank() ? "" : message;
        }
        return exception.getClass().getSimpleName();
    }

    static List<String> idStrings(List<Long> ids) {
        if (ids == null) {
            return List.of();
        }
        return ids.stream().map(String::valueOf).toList();
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.MILLIS);
    }
}
