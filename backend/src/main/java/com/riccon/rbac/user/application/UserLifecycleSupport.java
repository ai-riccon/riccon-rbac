package com.riccon.rbac.user.application;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

import com.riccon.rbac.audit.api.AuditConstants;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.platform.domain.BusinessException;
import com.riccon.rbac.role.api.PermissionCheckService;
import com.riccon.rbac.role.api.RoleAssignmentApi;
import com.riccon.rbac.role.api.RoleAssignmentInfo;
import com.riccon.rbac.user.domain.UserEnableStatus;
import com.riccon.rbac.user.domain.UserError;
import com.riccon.rbac.user.domain.UserFieldMasker;
import com.riccon.rbac.user.domain.UserRuleException;

/**
 * 用户生命周期写操作公共校验与异常转换助手。
 */
final class UserLifecycleSupport {

    private UserLifecycleSupport() {
    }

    static void requirePermission(PermissionCheckService service, AuthContext operator, String permissionCode) {
        if (!service.hasPermission(operator.userId(), permissionCode)) {
            throw new BusinessException(ApiErrorCode.COMMON_FORBIDDEN);
        }
    }

    static List<Long> validateRoles(RoleAssignmentApi roleAssignmentApi, List<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return List.of();
        }
        Map<Long, RoleAssignmentInfo> roles = roleAssignmentApi.findActiveRoles(roleIds);
        for (Long roleId : roleIds) {
            RoleAssignmentInfo info = roles.get(roleId);
            if (info == null) {
                throw new UserRuleException(UserError.ROLE_NOT_FOUND);
            }
            if (!"ENABLED".equals(info.enableStatus())) {
                throw new UserRuleException(UserError.ROLE_DISABLED);
            }
        }
        return roleIds;
    }

    static RuntimeException translate(RuntimeException exception) {
        if (exception instanceof UserRuleException ruleException) {
            return new UserOperationException(ruleException.getError());
        }
        return exception;
    }

    static String failureReason(RuntimeException exception) {
        if (exception instanceof UserOperationException
                || exception instanceof UserRuleException
                || exception instanceof BusinessException) {
            String message = exception.getMessage();
            return message == null || message.isBlank() ? "" : message;
        }
        return exception.getClass().getSimpleName();
    }

    static int statusOperationType(String statusText) {
        return UserEnableStatus.parseLabel(statusText)
                .map(status -> status == UserEnableStatus.ENABLED
                        ? AuditConstants.OPERATION_ENABLE
                        : AuditConstants.OPERATION_DISABLE)
                .orElse(AuditConstants.OPERATION_UPDATE);
    }

    static LocalDateTime now(Clock clock) {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.MILLIS);
    }

    static String resolveRealName(String existingRealName, String requestedRealName) {
        if (requestedRealName != null
                && (requestedRealName.equals(existingRealName)
                        || requestedRealName.equals(UserFieldMasker.maskRealName(existingRealName)))) {
            return existingRealName;
        }
        return requestedRealName;
    }

    static String maskAccount(String account) {
        if (account == null || account.isEmpty()) {
            return "";
        }
        if (account.length() < 3) {
            return "***";
        }
        return account.charAt(0) + "***" + account.charAt(account.length() - 1);
    }
}
