package com.riccon.rbac.user.application;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.riccon.rbac.audit.api.AuditConstants;
import com.riccon.rbac.auth.api.CredentialAdminApi;
import com.riccon.rbac.auth.api.SessionInvalidationApi;
import com.riccon.rbac.platform.application.IdempotencyResult;
import com.riccon.rbac.platform.application.IdempotencyService;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.platform.domain.BusinessException;
import com.riccon.rbac.role.api.DataScopeApi;
import com.riccon.rbac.role.api.PermissionCheckService;
import com.riccon.rbac.user.domain.UserAccount;
import com.riccon.rbac.user.domain.UserAccountRepository;
import com.riccon.rbac.user.domain.UserEnableStatus;
import com.riccon.rbac.user.domain.UserError;
import com.riccon.rbac.user.domain.UserRoleRepository;
import com.riccon.rbac.user.domain.UserRuleException;

/**
 * 用户启停、重置密码与删除应用服务：幂等、权限/数据范围、保护规则、凭证/会话协作与审计编排。
 */
@Service
public class UserSecurityLifecycleService {

    private static final String PERMISSION_STATUS = "sys:user:status";
    private static final String PERMISSION_RESET = "sys:user:reset-password";
    private static final String PERMISSION_DELETE = "sys:user:delete";
    private static final String INTERFACE_STATUS = "IF-USER-05";
    private static final String INTERFACE_RESET = "IF-USER-06";
    private static final String INTERFACE_DELETE = "IF-USER-07";

    private final UserAccountRepository userAccountRepository;
    private final UserRoleRepository userRoleRepository;
    private final DataScopeApi dataScopeApi;
    private final CredentialAdminApi credentialAdminApi;
    private final SessionInvalidationApi sessionInvalidationApi;
    private final IdempotencyService idempotencyService;
    private final PermissionCheckService permissionCheckService;
    private final UserAuditLogger auditLogger;
    private final Clock clock;

    public UserSecurityLifecycleService(
            UserAccountRepository userAccountRepository,
            UserRoleRepository userRoleRepository,
            DataScopeApi dataScopeApi,
            CredentialAdminApi credentialAdminApi,
            SessionInvalidationApi sessionInvalidationApi,
            IdempotencyService idempotencyService,
            PermissionCheckService permissionCheckService,
            UserAuditLogger auditLogger,
            Clock clock) {
        this.userAccountRepository = userAccountRepository;
        this.userRoleRepository = userRoleRepository;
        this.dataScopeApi = dataScopeApi;
        this.credentialAdminApi = credentialAdminApi;
        this.sessionInvalidationApi = sessionInvalidationApi;
        this.idempotencyService = idempotencyService;
        this.permissionCheckService = permissionCheckService;
        this.auditLogger = auditLogger;
        this.clock = clock;
    }

    public IdempotencyResult<UserStatusView> updateUserStatus(
            AuthContext operator,
            String sourceIp,
            String userIdText,
            String enableStatusText,
            Integer version,
            String idempotencyKey) {
        int[] operationType = {UserLifecycleSupport.statusOperationType(enableStatusText)};
        String[] targetId = {userIdText == null ? "" : userIdText};
        String[] targetName = {""};
        try {
            UserLifecycleSupport.requirePermission(permissionCheckService, operator, PERMISSION_STATUS);
            long userId = UserRequestParser.parseUserId(userIdText);
            operationType[0] = UserEnableStatus.parseLabel(enableStatusText)
                    .map(status -> status == UserEnableStatus.ENABLED
                            ? AuditConstants.OPERATION_ENABLE
                            : AuditConstants.OPERATION_DISABLE)
                    .orElse(AuditConstants.OPERATION_UPDATE);
            Map<String, Object> fingerprint = new LinkedHashMap<>();
            fingerprint.put("userId", userIdText);
            fingerprint.put("enableStatus", enableStatusText);
            fingerprint.put("version", version);
            int finalOperationType = operationType[0];
            return idempotencyService.execute(
                    INTERFACE_STATUS, idempotencyKey, operator.userId(), fingerprint,
                    UserStatusView.class,
                    () -> executeStatus(
                            operator, sourceIp, userId, enableStatusText, version,
                            finalOperationType, targetId, targetName));
        } catch (RuntimeException exception) {
            RuntimeException propagated = UserLifecycleSupport.translate(exception);
            auditLogger.recordFailure(
                    operator, sourceIp, operationType[0], targetId[0], targetName[0],
                    UserLifecycleSupport.failureReason(propagated));
            throw propagated;
        }
    }

    private UserStatusView executeStatus(
            AuthContext operator,
            String sourceIp,
            long userId,
            String enableStatusText,
            Integer version,
            int operationType,
            String[] targetId,
            String[] targetName) {
        UserAccount existing = userAccountRepository.findActiveById(userId)
                .orElseThrow(() -> new BusinessException(ApiErrorCode.COMMON_NOT_FOUND));
        targetId[0] = String.valueOf(existing.id());
        targetName[0] = existing.realName();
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
        List<Long> roleIds = userRoleRepository.findRoleIdsByUserId(existing.id());
        LocalDateTime now = UserLifecycleSupport.now(clock);
        UserAccount updated;
        if (existing.enableStatus() == targetStatus) {
            updated = existing;
        } else {
            if (!userAccountRepository.updateStatus(existing.id(), expectedVersion, targetStatus, now)) {
                throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
            }
            if (targetStatus == UserEnableStatus.DISABLED) {
                sessionInvalidationApi.invalidateUserSessions(existing.id(), null);
            }
            updated = new UserAccount(
                    existing.id(), existing.loginAccount(), existing.realName(), existing.deptId(),
                    targetStatus, existing.initialAdmin(), existing.version() + 1,
                    existing.createTime(), now);
        }
        auditLogger.recordSuccess(
                operator, sourceIp, operationType, existing.id(), existing.realName(),
                auditLogger.snapshot(existing, roleIds), auditLogger.snapshot(updated, roleIds));
        return new UserStatusView(String.valueOf(existing.id()), targetStatus.label(), updated.version());
    }

    public IdempotencyResult<UserIdVersionView> resetUserPassword(
            AuthContext operator,
            String sourceIp,
            String userIdText,
            String newPassword,
            Integer version,
            String idempotencyKey) {
        String[] targetId = {userIdText == null ? "" : userIdText};
        String[] targetName = {""};
        try {
            UserLifecycleSupport.requirePermission(permissionCheckService, operator, PERMISSION_RESET);
            long userId = UserRequestParser.parseUserId(userIdText);
            String password = UserRequestParser.validatePassword(newPassword);
            int expectedVersion = UserRequestParser.requireVersion(version);
            Map<String, Object> fingerprint = new LinkedHashMap<>();
            fingerprint.put("userId", userIdText);
            fingerprint.put("version", expectedVersion);
            return idempotencyService.execute(
                    INTERFACE_RESET, idempotencyKey, operator.userId(), fingerprint,
                    UserIdVersionView.class,
                    () -> executeReset(operator, sourceIp, userId, password, expectedVersion, targetId, targetName));
        } catch (RuntimeException exception) {
            RuntimeException propagated = UserLifecycleSupport.translate(exception);
            auditLogger.recordFailure(
                    operator, sourceIp, AuditConstants.OPERATION_RESET_PASSWORD, targetId[0], targetName[0],
                    UserLifecycleSupport.failureReason(propagated));
            throw propagated;
        }
    }

    private UserIdVersionView executeReset(
            AuthContext operator,
            String sourceIp,
            long userId,
            String newPassword,
            int expectedVersion,
            String[] targetId,
            String[] targetName) {
        UserAccount existing = userAccountRepository.findActiveById(userId)
                .orElseThrow(() -> new BusinessException(ApiErrorCode.COMMON_NOT_FOUND));
        targetId[0] = String.valueOf(existing.id());
        targetName[0] = existing.realName();
        if (!dataScopeApi.allows(operator.userId(), existing.deptId(), existing.id())) {
            throw new BusinessException(ApiErrorCode.COMMON_FORBIDDEN);
        }
        if (existing.version() != expectedVersion) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        credentialAdminApi.resetCredential(existing.id(), newPassword);
        LocalDateTime now = UserLifecycleSupport.now(clock);
        if (!userAccountRepository.incrementVersion(existing.id(), expectedVersion, now)) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        sessionInvalidationApi.invalidateUserSessions(existing.id(), null);
        List<Long> roleIds = userRoleRepository.findRoleIdsByUserId(existing.id());
        UserAccount updated = new UserAccount(
                existing.id(), existing.loginAccount(), existing.realName(), existing.deptId(),
                existing.enableStatus(), existing.initialAdmin(), existing.version() + 1,
                existing.createTime(), now);
        auditLogger.recordSuccess(
                operator, sourceIp, AuditConstants.OPERATION_RESET_PASSWORD, existing.id(),
                existing.realName(), auditLogger.snapshot(existing, roleIds),
                auditLogger.snapshot(updated, roleIds));
        return new UserIdVersionView(String.valueOf(existing.id()), updated.version());
    }

    public IdempotencyResult<Void> deleteUser(
            AuthContext operator,
            String sourceIp,
            String userIdText,
            String versionText,
            String idempotencyKey) {
        String[] targetId = {userIdText == null ? "" : userIdText};
        String[] targetName = {""};
        try {
            UserLifecycleSupport.requirePermission(permissionCheckService, operator, PERMISSION_DELETE);
            long userId = UserRequestParser.parseUserId(userIdText);
            int expectedVersion = UserRequestParser.parseVersionText(versionText);
            Map<String, Object> fingerprint = new LinkedHashMap<>();
            fingerprint.put("userId", userIdText);
            fingerprint.put("version", expectedVersion);
            return idempotencyService.execute(
                    INTERFACE_DELETE, idempotencyKey, operator.userId(), fingerprint, Void.class,
                    () -> {
                        executeDelete(operator, sourceIp, userId, expectedVersion, targetId, targetName);
                        return null;
                    });
        } catch (RuntimeException exception) {
            RuntimeException propagated = UserLifecycleSupport.translate(exception);
            auditLogger.recordFailure(
                    operator, sourceIp, AuditConstants.OPERATION_DELETE, targetId[0], targetName[0],
                    UserLifecycleSupport.failureReason(propagated));
            throw propagated;
        }
    }

    private void executeDelete(
            AuthContext operator,
            String sourceIp,
            long userId,
            int expectedVersion,
            String[] targetId,
            String[] targetName) {
        UserAccount existing = userAccountRepository.findActiveById(userId)
                .orElseThrow(() -> new BusinessException(ApiErrorCode.COMMON_NOT_FOUND));
        targetId[0] = String.valueOf(existing.id());
        targetName[0] = existing.realName();
        if (!dataScopeApi.allows(operator.userId(), existing.deptId(), existing.id())) {
            throw new BusinessException(ApiErrorCode.COMMON_FORBIDDEN);
        }
        if (existing.version() != expectedVersion) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        if (existing.id() == operator.userId()) {
            throw new UserRuleException(UserError.CANNOT_DELETE_CURRENT_USER);
        }
        if (existing.initialAdmin()) {
            throw new UserRuleException(UserError.INITIAL_ADMIN_CANNOT_DELETE);
        }
        List<Long> roleIds = userRoleRepository.findRoleIdsByUserId(existing.id());
        Map<String, Object> before = auditLogger.snapshot(existing, roleIds);
        LocalDateTime now = UserLifecycleSupport.now(clock);
        if (!userAccountRepository.logicalDelete(existing.id(), expectedVersion, now)) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        userRoleRepository.clearByUserDelete(existing.id(), now);
        credentialAdminApi.purgeCredential(existing.id());
        sessionInvalidationApi.invalidateUserSessions(existing.id(), null);
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("userId", String.valueOf(existing.id()));
        after.put("isDeleted", true);
        after.put("deleteToken", String.valueOf(existing.id()));
        after.put("version", existing.version() + 1);
        auditLogger.recordSuccess(
                operator, sourceIp, AuditConstants.OPERATION_DELETE, existing.id(), existing.realName(),
                before, after);
    }
}
