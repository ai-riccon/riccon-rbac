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
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.stereotype.Service;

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
import com.riccon.rbac.role.domain.RolePolicy;
import com.riccon.rbac.role.domain.RoleRepository;
import com.riccon.rbac.role.domain.RoleRuleException;

/**
 * 角色授权应用服务：编排 API-RBAC-003-05 权限项全量替换与 06 数据范围配置，实时读库与事务审计。
 */
@Service
public class RoleAuthorizationService {

    private static final Logger LOGGER = LoggerFactory.getLogger(RoleAuthorizationService.class);
    private static final int LOCK_RETRY_MAX_ATTEMPTS = 3;
    private static final long LOCK_RETRY_BASE_MILLIS = 20L;
    private static final String INTERFACE_ASSIGN_MENUS = "IF-ROLE-05";
    private static final String INTERFACE_DATA_SCOPE = "IF-ROLE-06";

    private final RoleRepository roleRepository;
    private final MenuQueryApi menuQueryApi;
    private final DeptQueryApi deptQueryApi;
    private final IdempotencyService idempotencyService;
    private final RoleAuditLogger auditLogger;
    private final Clock clock;

    public RoleAuthorizationService(
            RoleRepository roleRepository,
            MenuQueryApi menuQueryApi,
            DeptQueryApi deptQueryApi,
            IdempotencyService idempotencyService,
            RoleAuditLogger auditLogger,
            Clock clock) {
        this.roleRepository = roleRepository;
        this.menuQueryApi = menuQueryApi;
        this.deptQueryApi = deptQueryApi;
        this.idempotencyService = idempotencyService;
        this.auditLogger = auditLogger;
        this.clock = clock;
    }

    public IdempotencyResult<RoleIdVersionView> assignRoleMenus(
            AuthContext operator,
            String sourceIp,
            String roleIdText,
            List<String> menuIdsRaw,
            Integer version,
            String idempotencyKey) {
        String targetId = roleIdText == null ? "" : roleIdText;
        String[] targetName = {""};
        try {
            long roleId = RoleRequestParser.parseRoleId(roleIdText);
            List<Long> menuIds = RoleRequestParser.parseMenuIds(menuIdsRaw, true);
            int expectedVersion = RoleRequestParser.requireVersion(version);
            Map<String, Object> fingerprint = new LinkedHashMap<>();
            fingerprint.put("roleId", roleIdText);
            fingerprint.put("menuIds", RoleLifecycleService.idStrings(menuIds));
            fingerprint.put("version", expectedVersion);
            return executeWithLockRetry(INTERFACE_ASSIGN_MENUS, () -> idempotencyService.execute(
                    INTERFACE_ASSIGN_MENUS,
                    idempotencyKey,
                    operator.userId(),
                    fingerprint,
                    RoleIdVersionView.class,
                    () -> executeAssignMenus(
                            operator, sourceIp, roleId, menuIds, expectedVersion, targetName)));
        } catch (RuntimeException exception) {
            RuntimeException propagated = translate(exception);
            auditLogger.recordFailure(
                    operator, sourceIp, AuditConstants.OPERATION_ASSIGN_PERMISSION, targetId,
                    targetName[0], failureReason(propagated));
            throw propagated;
        }
    }

    private RoleIdVersionView executeAssignMenus(
            AuthContext operator,
            String sourceIp,
            long roleId,
            List<Long> menuIds,
            int expectedVersion,
            String[] targetName) {
        Role existing = roleRepository.findActiveById(roleId)
                .orElseThrow(() -> new BusinessException(ApiErrorCode.COMMON_NOT_FOUND));
        targetName[0] = existing.roleName();
        RolePolicy.validateMenuAssignment(existing);
        if (existing.version() != expectedVersion) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        RoleRequestParser.validateAssignableMenus(menuIds, menuQueryApi);
        List<Long> beforeMenuIds = roleRepository.findMenuIdsByRoleId(roleId);
        LocalDateTime now = now();
        if (!roleRepository.updateVersion(roleId, expectedVersion, now)) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        roleRepository.replaceRoleMenus(roleId, menuIds, now);
        int newVersion = existing.version() + 1;
        Map<String, Object> before = new LinkedHashMap<>();
        before.put("roleId", String.valueOf(roleId));
        before.put("roleName", existing.roleName());
        before.put("menuIds", RoleLifecycleService.idStrings(beforeMenuIds));
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("roleId", String.valueOf(roleId));
        after.put("roleName", existing.roleName());
        after.put("menuIds", RoleLifecycleService.idStrings(menuIds));
        auditLogger.recordSuccess(
                operator, sourceIp, AuditConstants.OPERATION_ASSIGN_PERMISSION, roleId,
                existing.roleName(), before, after);
        return new RoleIdVersionView(String.valueOf(roleId), newVersion);
    }

    public IdempotencyResult<RoleDataScopeView> updateRoleDataScope(
            AuthContext operator,
            String sourceIp,
            String roleIdText,
            String dataScopeTypeText,
            List<String> customDeptIdsRaw,
            Integer version,
            String idempotencyKey) {
        String targetId = roleIdText == null ? "" : roleIdText;
        String[] targetName = {""};
        try {
            long roleId = RoleRequestParser.parseRoleId(roleIdText);
            DataScopeType dataScopeType = RoleRequestParser.parseRequiredDataScopeType(dataScopeTypeText);
            List<Long> deptIds = RoleRequestParser.parseDeptIds(customDeptIdsRaw);
            int expectedVersion = RoleRequestParser.requireVersion(version);
            Map<String, Object> fingerprint = new LinkedHashMap<>();
            fingerprint.put("roleId", roleIdText);
            fingerprint.put("dataScopeType", dataScopeType.label());
            fingerprint.put("customDeptIds", RoleLifecycleService.idStrings(deptIds));
            fingerprint.put("version", expectedVersion);
            return executeWithLockRetry(INTERFACE_DATA_SCOPE, () -> idempotencyService.execute(
                    INTERFACE_DATA_SCOPE,
                    idempotencyKey,
                    operator.userId(),
                    fingerprint,
                    RoleDataScopeView.class,
                    () -> executeUpdateDataScope(
                            operator, sourceIp, roleId, dataScopeType, deptIds, expectedVersion, targetName)));
        } catch (RuntimeException exception) {
            RuntimeException propagated = translate(exception);
            auditLogger.recordFailure(
                    operator, sourceIp, AuditConstants.OPERATION_UPDATE_DATA_SCOPE, targetId,
                    targetName[0], failureReason(propagated));
            throw propagated;
        }
    }

    private RoleDataScopeView executeUpdateDataScope(
            AuthContext operator,
            String sourceIp,
            long roleId,
            DataScopeType dataScopeType,
            List<Long> deptIds,
            int expectedVersion,
            String[] targetName) {
        Role existing = roleRepository.findActiveById(roleId)
                .orElseThrow(() -> new BusinessException(ApiErrorCode.COMMON_NOT_FOUND));
        targetName[0] = existing.roleName();
        RolePolicy.validateDataScopeUpdate(existing);
        if (existing.version() != expectedVersion) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        List<Long> effectiveDeptIds = RoleRequestParser.validateDeptSelection(
                dataScopeType, deptIds, deptQueryApi);
        List<Long> beforeDeptIds = existing.dataScopeType() == DataScopeType.CUSTOM
                ? roleRepository.findCustomDeptIdsByRoleId(roleId)
                : List.of();
        LocalDateTime now = now();
        if (!roleRepository.updateDataScope(roleId, expectedVersion, dataScopeType, now)) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        roleRepository.replaceDataScopeDepts(roleId, effectiveDeptIds, now);
        int newVersion = existing.version() + 1;
        Map<String, Object> before = new LinkedHashMap<>();
        before.put("roleId", String.valueOf(roleId));
        before.put("roleName", existing.roleName());
        before.put("dataScopeType", existing.dataScopeType().label());
        before.put("customDeptIds", RoleLifecycleService.idStrings(beforeDeptIds));
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("roleId", String.valueOf(roleId));
        after.put("roleName", existing.roleName());
        after.put("dataScopeType", dataScopeType.label());
        after.put("customDeptIds", RoleLifecycleService.idStrings(effectiveDeptIds));
        auditLogger.recordSuccess(
                operator, sourceIp, AuditConstants.OPERATION_UPDATE_DATA_SCOPE, roleId,
                existing.roleName(), before, after);
        return new RoleDataScopeView(
                String.valueOf(roleId),
                dataScopeType.label(),
                RoleLifecycleService.idStrings(effectiveDeptIds),
                newVersion);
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

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.MILLIS);
    }
}
