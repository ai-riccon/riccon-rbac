package com.riccon.rbac.menu.application;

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
import com.riccon.rbac.menu.domain.MenuEnableStatus;
import com.riccon.rbac.menu.domain.MenuError;
import com.riccon.rbac.menu.domain.MenuNode;
import com.riccon.rbac.menu.domain.MenuNodeRepository;
import com.riccon.rbac.menu.domain.MenuRuleException;
import com.riccon.rbac.menu.domain.MenuTree;
import com.riccon.rbac.menu.domain.MenuType;
import com.riccon.rbac.platform.application.IdempotencyResult;
import com.riccon.rbac.platform.application.IdempotencyService;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.platform.domain.BusinessException;
import com.riccon.rbac.role.api.PermissionCheckService;
import com.riccon.rbac.role.api.RoleMenuCleanupService;

/**
 * 菜单管理应用服务：编排 API-RBAC-004-01 至 05 用例，执行幂等、乐观锁、事务内成功审计与失败审计，
 * 复用 IF-ROLE-12 校验编辑状态变更所需附加权限，并在删除时经 IF-ROLE-15 清理角色授权。
 */
@Service
public class MenuManagementService {

    private static final Logger LOGGER = LoggerFactory.getLogger(MenuManagementService.class);
    private static final int LOCK_RETRY_MAX_ATTEMPTS = 3;
    private static final long LOCK_RETRY_BASE_MILLIS = 20L;
    private static final String INTERFACE_CREATE = "IF-MENU-02";
    private static final String INTERFACE_UPDATE = "IF-MENU-03";
    private static final String INTERFACE_STATUS = "IF-MENU-04";
    private static final String INTERFACE_DELETE = "IF-MENU-05";
    private static final String PERMISSION_STATUS = "sys:menu:status";

    private final MenuNodeRepository menuNodeRepository;
    private final IdempotencyService idempotencyService;
    private final MenuAuditLogger auditLogger;
    private final PermissionCheckService permissionCheckService;
    private final RoleMenuCleanupService roleMenuCleanupService;
    private final Clock clock;

    public MenuManagementService(
            MenuNodeRepository menuNodeRepository,
            IdempotencyService idempotencyService,
            MenuAuditLogger auditLogger,
            PermissionCheckService permissionCheckService,
            RoleMenuCleanupService roleMenuCleanupService,
            Clock clock) {
        this.menuNodeRepository = menuNodeRepository;
        this.idempotencyService = idempotencyService;
        this.auditLogger = auditLogger;
        this.permissionCheckService = permissionCheckService;
        this.roleMenuCleanupService = roleMenuCleanupService;
        this.clock = clock;
    }

    /**
     * 查询菜单树：在只读事务中一次加载全部未删除节点并内存构树、同级排序。
     *
     * @return 菜单树视图
     */
    @Transactional(readOnly = true)
    public MenuTreeView getMenuTree() {
        MenuTree tree = new MenuTree(menuNodeRepository.findAllActive());
        List<MenuTreeNodeView> menus = tree.buildTree().stream().map(MenuViewAssembler::toView).toList();
        return new MenuTreeView(menus);
    }

    /**
     * 新增菜单节点（IF-MENU-02）：校验请求参数与领域层级约束，按幂等键执行，成功审计随业务事务提交、失败审计独立事务记录。
     *
     * @param operator 操作人认证上下文
     * @param sourceIp 来源地址
     * @param parentIdText 上级节点标识文本，0 为根级
     * @param menuName 节点名称
     * @param menuTypeText 节点类型编码
     * @param permissionCode 权限标识，目录必须为空
     * @param displayOrder 显示顺序
     * @param enableStatusText 初始状态编码，缺省 ENABLED
     * @param idempotencyKey 幂等键
     * @return 新节点标识与版本及是否重放
     */
    public IdempotencyResult<MenuIdVersionView> createMenu(
            AuthContext operator,
            String sourceIp,
            String parentIdText,
            String menuName,
            String menuTypeText,
            String permissionCode,
            Integer displayOrder,
            String enableStatusText,
            String idempotencyKey) {
        String targetName = menuName == null ? "" : menuName;
        try {
            long parentId = MenuRequestParser.parseParentId(parentIdText);
            MenuType menuType = MenuRequestParser.parseMenuType(menuTypeText);
            MenuEnableStatus enableStatus = MenuRequestParser.parseCreateStatus(enableStatusText);
            MenuRequestParser.validateMenuName(menuName);
            MenuRequestParser.validatePermissionCodeLength(permissionCode);
            if (displayOrder == null) {
                throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
            }
            Map<String, Object> fingerprint = new LinkedHashMap<>();
            fingerprint.put("parentId", String.valueOf(parentId));
            fingerprint.put("menuName", menuName);
            fingerprint.put("menuType", menuType.label());
            fingerprint.put("permissionCode", permissionCode);
            fingerprint.put("displayOrder", displayOrder);
            fingerprint.put("enableStatus", enableStatus.label());
            return executeWithLockRetry(INTERFACE_CREATE, () -> idempotencyService.execute(
                    INTERFACE_CREATE,
                    idempotencyKey,
                    operator.userId(),
                    fingerprint,
                    MenuIdVersionView.class,
                    () -> executeCreate(
                            operator, sourceIp, parentId, menuName, menuType, permissionCode,
                            displayOrder, enableStatus)));
        } catch (RuntimeException exception) {
            RuntimeException propagated = translateDomainException(exception);
            auditLogger.recordFailure(
                    operator, sourceIp, AuditConstants.OPERATION_CREATE, "", targetName, failureReason(propagated));
            throw propagated;
        }
    }

    private MenuIdVersionView executeCreate(
            AuthContext operator,
            String sourceIp,
            long parentId,
            String menuName,
            MenuType menuType,
            String permissionCode,
            int displayOrder,
            MenuEnableStatus enableStatus) {
        LocalDateTime now = now();
        // 锁定全部未删除菜单节点，串行化树结构写操作并校验收缩于当前快照的层级与唯一性不变量。
        MenuTree tree = new MenuTree(menuNodeRepository.findAllActiveForUpdate());
        tree.validateCreate(parentId, menuName, menuType, permissionCode, displayOrder);
        MenuNode draft = new MenuNode(
                0L, parentId, menuName, menuType, permissionCode, displayOrder, enableStatus, 0, now);
        long menuId;
        try {
            menuId = menuNodeRepository.insert(draft);
        } catch (DuplicateKeyException exception) {
            throw translateDuplicateKey(exception, permissionCode);
        }
        MenuNode created = new MenuNode(
                menuId, parentId, menuName, menuType, permissionCode, displayOrder, enableStatus, 0, now);
        auditLogger.recordSuccess(
                operator, sourceIp, AuditConstants.OPERATION_CREATE, menuId, menuName,
                Map.of(), auditLogger.snapshot(created));
        return new MenuIdVersionView(String.valueOf(menuId), 0);
    }

    /**
     * 编辑菜单节点（IF-MENU-03）：按固定顺序校验类型不可改、循环与层级、权限标识、同级名称与显示顺序，按 version 乐观锁更新。
     *
     * @param operator 操作人认证上下文
     * @param sourceIp 来源地址
     * @param menuIdText 目标节点标识文本
     * @param parentIdText 目标上级标识文本
     * @param menuName 目标名称
     * @param menuTypeText 目标类型编码，必须与当前类型一致
     * @param permissionCode 目标权限标识
     * @param displayOrder 目标显示顺序
     * @param enableStatusText 目标状态编码
     * @param version 请求乐观锁版本号
     * @param idempotencyKey 幂等键
     * @return 节点标识与更新后版本及是否重放
     */
    public IdempotencyResult<MenuIdVersionView> updateMenu(
            AuthContext operator,
            String sourceIp,
            String menuIdText,
            String parentIdText,
            String menuName,
            String menuTypeText,
            String permissionCode,
            Integer displayOrder,
            String enableStatusText,
            Integer version,
            String idempotencyKey) {
        String targetId = menuIdText == null ? "" : menuIdText;
        String[] targetName = {menuName == null ? "" : menuName};
        try {
            long menuId = MenuRequestParser.parseMenuId(menuIdText);
            long parentId = MenuRequestParser.parseParentId(parentIdText);
            MenuType menuType = MenuRequestParser.parseMenuType(menuTypeText);
            MenuEnableStatus enableStatus = MenuRequestParser.parseStatus(enableStatusText);
            MenuRequestParser.validateMenuName(menuName);
            MenuRequestParser.validatePermissionCodeLength(permissionCode);
            if (displayOrder == null) {
                throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
            }
            int expectedVersion = MenuRequestParser.requireVersion(version);
            Map<String, Object> fingerprint = new LinkedHashMap<>();
            fingerprint.put("menuId", menuIdText);
            fingerprint.put("parentId", String.valueOf(parentId));
            fingerprint.put("menuName", menuName);
            fingerprint.put("menuType", menuType.label());
            fingerprint.put("permissionCode", permissionCode);
            fingerprint.put("displayOrder", displayOrder);
            fingerprint.put("enableStatus", enableStatus.label());
            fingerprint.put("version", expectedVersion);
            return executeWithLockRetry(INTERFACE_UPDATE, () -> idempotencyService.execute(
                    INTERFACE_UPDATE,
                    idempotencyKey,
                    operator.userId(),
                    fingerprint,
                    MenuIdVersionView.class,
                    () -> executeUpdate(
                            operator, sourceIp, menuId, parentId, menuName, menuType, permissionCode,
                            displayOrder, enableStatus, expectedVersion, targetName)));
        } catch (RuntimeException exception) {
            RuntimeException propagated = translateDomainException(exception);
            auditLogger.recordFailure(
                    operator, sourceIp, AuditConstants.OPERATION_UPDATE, targetId, targetName[0],
                    failureReason(propagated));
            throw propagated;
        }
    }

    private MenuIdVersionView executeUpdate(
            AuthContext operator,
            String sourceIp,
            long menuId,
            long parentId,
            String menuName,
            MenuType menuType,
            String permissionCode,
            int displayOrder,
            MenuEnableStatus enableStatus,
            int expectedVersion,
            String[] targetName) {
        LocalDateTime now = now();
        MenuTree tree = new MenuTree(menuNodeRepository.findAllActiveForUpdate());
        MenuNode existing = tree.find(menuId)
                .orElseThrow(() -> new BusinessException(ApiErrorCode.COMMON_NOT_FOUND));
        targetName[0] = existing.menuName();
        tree.validateUpdate(existing, parentId, menuName, menuType, permissionCode, displayOrder);
        if (enableStatus != existing.enableStatus()
                && !permissionCheckService.hasPermission(operator.userId(), PERMISSION_STATUS)) {
            throw new BusinessException(ApiErrorCode.COMMON_FORBIDDEN);
        }
        boolean updated;
        try {
            updated = menuNodeRepository.updateInfo(
                    menuId, expectedVersion, parentId, menuName, permissionCode, displayOrder, enableStatus, now);
        } catch (DuplicateKeyException exception) {
            throw translateDuplicateKey(exception, permissionCode);
        }
        if (!updated) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        int newVersion = existing.version() + 1;
        MenuNode updatedNode = new MenuNode(
                menuId, parentId, menuName, menuType, permissionCode, displayOrder, enableStatus,
                newVersion, existing.createTime());
        auditLogger.recordSuccess(
                operator, sourceIp, AuditConstants.OPERATION_UPDATE, menuId, existing.menuName(),
                auditLogger.snapshot(existing), auditLogger.snapshot(updatedNode));
        return new MenuIdVersionView(String.valueOf(menuId), newVersion);
    }

    /**
     * 启用或停用菜单节点（IF-MENU-04）：同状态不改变数据返回当前版本，状态变更递增版本并记录启停审计。
     *
     * @param operator 操作人认证上下文
     * @param sourceIp 来源地址
     * @param menuIdText 目标节点标识文本
     * @param enableStatusText 目标状态编码
     * @param version 请求乐观锁版本号
     * @param idempotencyKey 幂等键
     * @return 启停结果及是否重放
     */
    public IdempotencyResult<MenuStatusView> updateMenuStatus(
            AuthContext operator,
            String sourceIp,
            String menuIdText,
            String enableStatusText,
            Integer version,
            String idempotencyKey) {
        String targetId = menuIdText == null ? "" : menuIdText;
        String[] targetName = {""};
        int operationType = MenuRequestParser.resolveStatusOperationType(enableStatusText);
        try {
            long menuId = MenuRequestParser.parseMenuId(menuIdText);
            MenuEnableStatus enableStatus = MenuRequestParser.parseStatus(enableStatusText);
            int expectedVersion = MenuRequestParser.requireVersion(version);
            operationType = MenuRequestParser.statusOperationType(enableStatus);
            Map<String, Object> fingerprint = new LinkedHashMap<>();
            fingerprint.put("menuId", menuIdText);
            fingerprint.put("enableStatus", enableStatus.label());
            fingerprint.put("version", expectedVersion);
            int auditOperationType = operationType;
            return executeWithLockRetry(INTERFACE_STATUS, () -> idempotencyService.execute(
                    INTERFACE_STATUS,
                    idempotencyKey,
                    operator.userId(),
                    fingerprint,
                    MenuStatusView.class,
                    () -> executeStatus(
                            operator, sourceIp, menuId, enableStatus, expectedVersion,
                            targetName, auditOperationType)));
        } catch (RuntimeException exception) {
            RuntimeException propagated = translateDomainException(exception);
            auditLogger.recordFailure(
                    operator, sourceIp, operationType, targetId, targetName[0],
                    failureReason(propagated));
            throw propagated;
        }
    }

    private MenuStatusView executeStatus(
            AuthContext operator,
            String sourceIp,
            long menuId,
            MenuEnableStatus enableStatus,
            int expectedVersion,
            String[] targetName,
            int operationType) {
        LocalDateTime now = now();
        MenuTree tree = new MenuTree(menuNodeRepository.findAllActiveForUpdate());
        MenuNode existing = tree.find(menuId)
                .orElseThrow(() -> new BusinessException(ApiErrorCode.COMMON_NOT_FOUND));
        targetName[0] = existing.menuName();
        if (existing.version() != expectedVersion) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        MenuNode updatedNode;
        if (existing.enableStatus() == enableStatus) {
            updatedNode = existing;
        } else {
            boolean updated = menuNodeRepository.updateStatus(menuId, expectedVersion, enableStatus, now);
            if (!updated) {
                throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
            }
            updatedNode = new MenuNode(
                    menuId, existing.parentId(), existing.menuName(), existing.menuType(),
                    existing.permissionCode(), existing.displayOrder(), enableStatus,
                    existing.version() + 1, existing.createTime());
        }
        auditLogger.recordSuccess(
                operator, sourceIp, operationType, menuId, existing.menuName(),
                auditLogger.snapshot(existing), auditLogger.snapshot(updatedNode));
        return new MenuStatusView(String.valueOf(menuId), enableStatus.label(), updatedNode.version());
    }

    /**
     * 删除菜单节点（IF-MENU-05）：存在子节点返回 140010；无子节点时按 version 逻辑删除，并在同一本地事务经
     * IF-ROLE-15 清理全部角色对该节点的授权、递增受影响角色版本，记录包含 affectedRoleCount 的删除审计。
     *
     * @param operator 操作人认证上下文
     * @param sourceIp 来源地址
     * @param menuIdText 目标节点标识文本
     * @param versionText 查询参数 version 文本
     * @param idempotencyKey 幂等键
     * @return 删除结果及是否重放
     */
    public IdempotencyResult<MenuDeleteResultView> deleteMenu(
            AuthContext operator,
            String sourceIp,
            String menuIdText,
            String versionText,
            String idempotencyKey) {
        String targetId = menuIdText == null ? "" : menuIdText;
        String[] targetName = {""};
        try {
            long menuId = MenuRequestParser.parseMenuId(menuIdText);
            int expectedVersion = MenuRequestParser.parseVersionText(versionText);
            Map<String, Object> fingerprint = new LinkedHashMap<>();
            fingerprint.put("menuId", menuIdText);
            fingerprint.put("version", expectedVersion);
            return executeWithLockRetry(INTERFACE_DELETE, () -> idempotencyService.execute(
                    INTERFACE_DELETE,
                    idempotencyKey,
                    operator.userId(),
                    fingerprint,
                    MenuDeleteResultView.class,
                    () -> executeDelete(operator, sourceIp, menuId, expectedVersion, targetName)));
        } catch (RuntimeException exception) {
            RuntimeException propagated = translateDomainException(exception);
            auditLogger.recordFailure(
                    operator, sourceIp, AuditConstants.OPERATION_DELETE, targetId, targetName[0],
                    failureReason(propagated));
            throw propagated;
        }
    }

    private MenuDeleteResultView executeDelete(
            AuthContext operator,
            String sourceIp,
            long menuId,
            int expectedVersion,
            String[] targetName) {
        LocalDateTime now = now();
        MenuTree tree = new MenuTree(menuNodeRepository.findAllActiveForUpdate());
        MenuNode existing = tree.find(menuId)
                .orElseThrow(() -> new BusinessException(ApiErrorCode.COMMON_NOT_FOUND));
        targetName[0] = existing.menuName();
        tree.validateDelete(existing);
        boolean deleted = menuNodeRepository.logicalDelete(menuId, expectedVersion, now);
        if (!deleted) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        int affectedRoleCount = roleMenuCleanupService.cleanupMenuRoleAssignments(menuId);
        Map<String, Object> changeAfter = new LinkedHashMap<>();
        changeAfter.put("menuId", String.valueOf(menuId));
        changeAfter.put("isDeleted", true);
        changeAfter.put("deleteToken", String.valueOf(menuId));
        changeAfter.put("affectedRoleCount", affectedRoleCount);
        auditLogger.recordSuccess(
                operator, sourceIp, AuditConstants.OPERATION_DELETE, menuId, existing.menuName(),
                auditLogger.snapshot(existing), changeAfter);
        return new MenuDeleteResultView(affectedRoleCount);
    }

    private MenuOperationException translateDuplicateKey(DuplicateKeyException exception, String permissionCode) {
        String message = exception.getMessage() == null ? "" : exception.getMessage();
        if (message.contains("uk_menu_node_permission_code_delete_token")) {
            return new MenuOperationException(MenuError.PERMISSION_CODE_EXISTS);
        }
        if (message.contains("uk_menu_node_parent_id_menu_name_delete_token")) {
            return new MenuOperationException(MenuError.SIBLING_NAME_EXISTS);
        }
        return new MenuOperationException(
                permissionCode != null ? MenuError.PERMISSION_CODE_EXISTS : MenuError.SIBLING_NAME_EXISTS);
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
                LOGGER.warn("菜单树写操作遇到数据库锁冲突，准备重试 attempt={} interface={}", attempt, interfaceCode);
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
        if (exception instanceof MenuRuleException ruleException) {
            return new MenuOperationException(ruleException.getError());
        }
        return exception;
    }

    private String failureReason(RuntimeException exception) {
        if (exception instanceof MenuOperationException
                || exception instanceof MenuRuleException
                || exception instanceof BusinessException) {
            String message = exception.getMessage();
            return message == null || message.isBlank() ? "" : message;
        }
        return exception.getClass().getSimpleName();
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.MILLIS);
    }
}
