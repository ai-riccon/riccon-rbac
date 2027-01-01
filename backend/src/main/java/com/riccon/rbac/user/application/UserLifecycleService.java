package com.riccon.rbac.user.application;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import com.riccon.rbac.audit.api.AuditConstants;
import com.riccon.rbac.auth.api.CredentialAdminApi;
import com.riccon.rbac.auth.api.SessionInvalidationApi;
import com.riccon.rbac.dept.api.DeptQueryApi;
import com.riccon.rbac.platform.application.IdempotencyResult;
import com.riccon.rbac.platform.application.IdempotencyService;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.platform.domain.BusinessException;
import com.riccon.rbac.role.api.DataScopeApi;
import com.riccon.rbac.role.api.PermissionCheckService;
import com.riccon.rbac.role.api.RoleAssignmentApi;
import com.riccon.rbac.user.domain.UserAccount;
import com.riccon.rbac.user.domain.UserAccountRepository;
import com.riccon.rbac.user.domain.UserEnableStatus;
import com.riccon.rbac.user.domain.UserError;
import com.riccon.rbac.user.domain.UserRoleRepository;
import com.riccon.rbac.user.domain.UserRuleException;

/**
 * 用户新增与编辑应用服务：幂等、权限/数据范围、乐观锁、字段校验、凭证/会话协作与审计编排。
 */
@Service
public class UserLifecycleService {

    private static final String PERMISSION_CREATE = "sys:user:create";
    private static final String PERMISSION_UPDATE = "sys:user:update";
    private static final String PERMISSION_STATUS = "sys:user:status";
    private static final String INTERFACE_CREATE = "IF-USER-03";
    private static final String INTERFACE_UPDATE = "IF-USER-04";

    private final UserAccountRepository userAccountRepository;
    private final UserRoleRepository userRoleRepository;
    private final DataScopeApi dataScopeApi;
    private final RoleAssignmentApi roleAssignmentApi;
    private final DeptQueryApi deptQueryApi;
    private final CredentialAdminApi credentialAdminApi;
    private final SessionInvalidationApi sessionInvalidationApi;
    private final IdempotencyService idempotencyService;
    private final PermissionCheckService permissionCheckService;
    private final UserAuditLogger auditLogger;
    private final Clock clock;

    public UserLifecycleService(
            UserAccountRepository userAccountRepository,
            UserRoleRepository userRoleRepository,
            DataScopeApi dataScopeApi,
            RoleAssignmentApi roleAssignmentApi,
            DeptQueryApi deptQueryApi,
            CredentialAdminApi credentialAdminApi,
            SessionInvalidationApi sessionInvalidationApi,
            IdempotencyService idempotencyService,
            PermissionCheckService permissionCheckService,
            UserAuditLogger auditLogger,
            Clock clock) {
        this.userAccountRepository = userAccountRepository;
        this.userRoleRepository = userRoleRepository;
        this.dataScopeApi = dataScopeApi;
        this.roleAssignmentApi = roleAssignmentApi;
        this.deptQueryApi = deptQueryApi;
        this.credentialAdminApi = credentialAdminApi;
        this.sessionInvalidationApi = sessionInvalidationApi;
        this.idempotencyService = idempotencyService;
        this.permissionCheckService = permissionCheckService;
        this.auditLogger = auditLogger;
        this.clock = clock;
    }

    public IdempotencyResult<UserIdVersionView> createUser(
            AuthContext operator,
            String sourceIp,
            String loginAccount,
            String realName,
            String deptIdText,
            List<String> roleIdsRaw,
            String initialPassword,
            String idempotencyKey) {
        String[] targetId = {""};
        String[] targetName = {loginAccount == null ? "" : loginAccount};
        try {
            UserLifecycleSupport.requirePermission(permissionCheckService, operator, PERMISSION_CREATE);
            String account = UserRequestParser.validateLoginAccount(loginAccount);
            String name = UserRequestParser.validateRealName(realName);
            long deptId = UserRequestParser.parseRequiredDeptId(deptIdText);
            List<Long> roleIds = UserRequestParser.parseRoleIds(roleIdsRaw, false);
            String password = UserRequestParser.validatePassword(initialPassword);
            Map<String, Object> fingerprint = new LinkedHashMap<>();
            fingerprint.put("deptId", String.valueOf(deptId));
            fingerprint.put("roleIds", roleIds.stream().map(String::valueOf).toList());
            fingerprint.put("loginAccount", account);
            fingerprint.put("realName", name);
            return idempotencyService.execute(
                    INTERFACE_CREATE, idempotencyKey, operator.userId(), fingerprint,
                    UserIdVersionView.class,
                    () -> executeCreate(operator, sourceIp, account, name, deptId, roleIds, password,
                            targetId, targetName));
        } catch (RuntimeException exception) {
            RuntimeException propagated = UserLifecycleSupport.translate(exception);
            auditLogger.recordFailure(
                    operator, sourceIp, AuditConstants.OPERATION_CREATE, targetId[0], targetName[0],
                    UserLifecycleSupport.failureReason(propagated));
            throw propagated;
        }
    }

    private UserIdVersionView executeCreate(
            AuthContext operator,
            String sourceIp,
            String loginAccount,
            String realName,
            long deptId,
            List<Long> roleIds,
            String initialPassword,
            String[] targetId,
            String[] targetName) {
        if (userAccountRepository.findActiveByLoginAccount(loginAccount).isPresent()) {
            throw new UserRuleException(UserError.LOGIN_ACCOUNT_EXISTS);
        }
        if (!deptQueryApi.existsActive(deptId)) {
            throw new UserRuleException(UserError.DEPT_NOT_FOUND);
        }
        if (!dataScopeApi.allows(operator.userId(), deptId, 0L)) {
            throw new BusinessException(ApiErrorCode.COMMON_FORBIDDEN);
        }
        List<Long> effectiveRoleIds = UserLifecycleSupport.validateRoles(roleAssignmentApi, roleIds);
        LocalDateTime now = UserLifecycleSupport.now(clock);
        UserAccount draft = new UserAccount(
                0L, loginAccount, realName, deptId, UserEnableStatus.ENABLED, false, 0, now, now);
        long userId;
        try {
            userId = userAccountRepository.insert(draft);
        } catch (DuplicateKeyException exception) {
            throw new UserRuleException(UserError.LOGIN_ACCOUNT_EXISTS);
        }
        targetId[0] = String.valueOf(userId);
        targetName[0] = realName;
        credentialAdminApi.createCredential(userId, initialPassword);
        userRoleRepository.replaceRoles(userId, effectiveRoleIds, now);
        UserAccount created = new UserAccount(
                userId, loginAccount, realName, deptId, UserEnableStatus.ENABLED, false, 0, now, now);
        auditLogger.recordSuccess(
                operator, sourceIp, AuditConstants.OPERATION_CREATE, userId, realName,
                Map.of(), auditLogger.snapshot(created, effectiveRoleIds));
        return new UserIdVersionView(String.valueOf(userId), 0);
    }

    public IdempotencyResult<UserIdVersionView> updateUser(
            AuthContext operator,
            String sourceIp,
            String userIdText,
            String loginAccount,
            String realName,
            String deptIdText,
            List<String> roleIdsRaw,
            String enableStatusText,
            Integer version,
            String idempotencyKey) {
        String[] targetId = {userIdText == null ? "" : userIdText};
        String[] targetName = {""};
        try {
            UserLifecycleSupport.requirePermission(permissionCheckService, operator, PERMISSION_UPDATE);
            long userId = UserRequestParser.parseUserId(userIdText);
            Map<String, Object> fingerprint = new LinkedHashMap<>();
            fingerprint.put("userId", userIdText);
            fingerprint.put("deptId", deptIdText);
            fingerprint.put("roleIds", roleIdsRaw == null ? null : List.copyOf(roleIdsRaw));
            fingerprint.put("enableStatus", enableStatusText);
            fingerprint.put("version", version);
            fingerprint.put("loginAccount", loginAccount);
            fingerprint.put("realName", realName);
            return idempotencyService.execute(
                    INTERFACE_UPDATE, idempotencyKey, operator.userId(), fingerprint,
                    UserIdVersionView.class,
                    () -> executeUpdate(
                            operator, sourceIp, userId, loginAccount, realName, deptIdText,
                            roleIdsRaw, enableStatusText, version, targetId, targetName));
        } catch (RuntimeException exception) {
            RuntimeException propagated = UserLifecycleSupport.translate(exception);
            auditLogger.recordFailure(
                    operator, sourceIp, AuditConstants.OPERATION_UPDATE, targetId[0], targetName[0],
                    UserLifecycleSupport.failureReason(propagated));
            throw propagated;
        }
    }

    private UserIdVersionView executeUpdate(
            AuthContext operator,
            String sourceIp,
            long userId,
            String loginAccount,
            String realName,
            String deptIdText,
            List<String> roleIdsRaw,
            String enableStatusText,
            Integer version,
            String[] targetId,
            String[] targetName) {
        boolean hasStatusPermission = permissionCheckService.hasPermission(operator.userId(), PERMISSION_STATUS);
        UserAccount existing = userAccountRepository.findActiveById(userId).orElse(null);
        if (existing == null) {
            if (!hasStatusPermission) {
                throw new BusinessException(ApiErrorCode.COMMON_FORBIDDEN);
            }
            throw new BusinessException(ApiErrorCode.COMMON_NOT_FOUND);
        }
        targetId[0] = String.valueOf(existing.id());
        targetName[0] = existing.realName();
        if (!hasStatusPermission) {
            UserEnableStatus requested;
            try {
                requested = UserRequestParser.parseRequiredStatus(enableStatusText);
            } catch (RuntimeException exception) {
                throw new BusinessException(ApiErrorCode.COMMON_FORBIDDEN);
            }
            if (requested != existing.enableStatus()) {
                throw new BusinessException(ApiErrorCode.COMMON_FORBIDDEN);
            }
        }
        if (!dataScopeApi.allows(operator.userId(), existing.deptId(), existing.id())) {
            throw new BusinessException(ApiErrorCode.COMMON_FORBIDDEN);
        }
        int expectedVersion = UserRequestParser.requireVersion(version);
        if (existing.version() != expectedVersion) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        UserEnableStatus targetStatus = UserRequestParser.parseRequiredStatus(enableStatusText);
        if (targetStatus == UserEnableStatus.DISABLED && existing.initialAdmin()) {
            throw new UserRuleException(UserError.INITIAL_ADMIN_CANNOT_DISABLE);
        }
        String optionalAccount = UserRequestParser.validateOptionalLoginAccount(loginAccount);
        if (optionalAccount != null && !optionalAccount.equals(existing.loginAccount())) {
            throw new UserRuleException(UserError.LOGIN_ACCOUNT_IMMUTABLE);
        }
        String resolvedRealName = UserLifecycleSupport.resolveRealName(existing.realName(), realName);
        String validatedRealName = UserRequestParser.validateRealName(resolvedRealName);
        long deptId = UserRequestParser.parseRequiredDeptId(deptIdText);
        if (!deptQueryApi.existsActive(deptId)) {
            throw new UserRuleException(UserError.DEPT_NOT_FOUND);
        }
        if (!dataScopeApi.allows(operator.userId(), deptId, 0L)) {
            throw new BusinessException(ApiErrorCode.COMMON_FORBIDDEN);
        }
        List<Long> roleIds = UserRequestParser.parseRoleIds(roleIdsRaw, true);
        List<Long> effectiveRoleIds = UserLifecycleSupport.validateRoles(roleAssignmentApi, roleIds);
        List<Long> beforeRoleIds = userRoleRepository.findRoleIdsByUserId(existing.id());
        LocalDateTime now = UserLifecycleSupport.now(clock);
        if (!userAccountRepository.updateInfo(
                existing.id(), expectedVersion, validatedRealName, deptId, targetStatus, now)) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        userRoleRepository.replaceRoles(existing.id(), effectiveRoleIds, now);
        if (targetStatus == UserEnableStatus.DISABLED && existing.enableStatus() != UserEnableStatus.DISABLED) {
            sessionInvalidationApi.invalidateUserSessions(existing.id(), null);
        }
        UserAccount updated = new UserAccount(
                existing.id(), existing.loginAccount(), validatedRealName, deptId, targetStatus,
                existing.initialAdmin(), existing.version() + 1, existing.createTime(), now);
        auditLogger.recordSuccess(
                operator, sourceIp, AuditConstants.OPERATION_UPDATE, existing.id(), validatedRealName,
                auditLogger.snapshot(existing, beforeRoleIds),
                auditLogger.snapshot(updated, effectiveRoleIds));
        return new UserIdVersionView(String.valueOf(existing.id()), updated.version());
    }
}
