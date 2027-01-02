package com.riccon.rbac.audit;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

import com.riccon.rbac.platform.AbstractIntegrationTest.HttpResult;
import com.riccon.rbac.user.AbstractUserIntegrationTest;

/**
 * 审计模块集成测试公共夹具：复用用户/权限种子与 HTTP 请求工具，提供审计查询、完整账号、
 * 审计日志行种子与安全策略/改密请求辅助方法。
 */
public abstract class AbstractAuditIntegrationTest extends AbstractUserIntegrationTest {

    protected static final String PERM_AUDIT_QUERY = "sys:audit:query";
    protected static final String PERM_DEPT_DELETE = "sys:dept:delete";
    protected static final String PERM_SESSION_FORCE_LOGOUT = "sys:session:force-logout";
    protected static final String PERM_POLICY_VIEW = "sys:security-policy:view";
    protected static final String PERM_POLICY_UPDATE = "sys:security-policy:update";
    protected static final String PWD_WRONG_8 = "Wrong1234";
    protected static final String PWD_TEMP_VALID = "Temp1234";
    protected static final String PWD_NEW_VALID = "Newpass5678";

    protected String loginAuditAdmin(String account, String... perms) {
        return loginAsAdmin(account, 1L, 1, false, perms);
    }

    protected String loginSensitiveAdmin(String account, String... perms) {
        return loginAsAdmin(account, 1L, 1, true, perms);
    }

    protected HttpResult getOperationLogs(String token, String query) {
        return request("GET", pathWithQuery("/v1/audit/operation-logs", query), null, token, null);
    }

    protected HttpResult getLoginLogs(String token, String query) {
        return request("GET", pathWithQuery("/v1/audit/login-logs", query), null, token, null);
    }

    protected HttpResult viewFullAccounts(String token, Map<String, Object> body) {
        return request("POST", "/v1/audit/full-accounts", body, token, null);
    }

    protected Map<String, Object> fullAccountBody(String logType, String logId, String operateTime) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("logType", logType);
        body.put("logId", logId);
        body.put("operateTime", operateTime);
        return body;
    }

    protected HttpResult changeOwnPassword(
            String token, String oldPassword, String newPassword, String confirmPassword, String key) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("oldPassword", oldPassword);
        body.put("newPassword", newPassword);
        body.put("confirmPassword", confirmPassword);
        return request("POST", "/v1/auth/password/change", body, token, idempotency(key));
    }

    protected HttpResult putSecurityPolicy(String token, Map<String, Object> body, String key) {
        return request("PUT", "/v1/auth/security-policy", body, token, idempotency(key));
    }

    protected Map<String, Object> policyBody(int passwordMinLength, int version) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("passwordMinLength", passwordMinLength);
        body.put("passwordMaxLength", 20);
        body.put("passwordRequiredCategories", 3);
        body.put("passwordExpireDays", 90);
        body.put("sessionIdleMinutes", 30);
        body.put("sessionAbsoluteHours", 8);
        body.put("captchaExpireMinutes", 5);
        body.put("loginFailThreshold", 5);
        body.put("loginLockMinutes", 15);
        body.put("version", version);
        return body;
    }

    protected void markPasswordChangeRequired(long userId) {
        jdbcTemplate.update(
                "UPDATE auth_credential SET is_password_change_required = 1 WHERE user_id = ?", userId);
    }

    protected void clearLoginLogs() {
        jdbcTemplate.update("DELETE FROM audit_login_log");
    }

    protected void seedOperationLog(
            long id,
            String operateTime,
            String operatorAccount,
            String sourceIp,
            int moduleType,
            int operationType,
            int targetType,
            String targetId,
            String targetName,
            int resultStatus,
            String changeBefore,
            String changeAfter,
            String extraInfo,
            String failureReason) {
        jdbcTemplate.update(
                "INSERT INTO audit_operation_log (id, operate_time, operator_id, operator_account, source_ip, "
                        + "module_type, operation_type, target_type, target_id, target_name, result_status, "
                        + "change_before, change_after, extra_info, failure_reason) "
                        + "VALUES (?, ?, 1, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                id,
                LocalDateTime.parse(operateTime),
                operatorAccount,
                sourceIp,
                moduleType,
                operationType,
                targetType,
                targetId,
                targetName,
                resultStatus,
                changeBefore,
                changeAfter,
                extraInfo,
                failureReason);
    }

    protected void seedLoginLog(
            long id,
            String operateTime,
            String loginAccount,
            int eventType,
            String sourceIp,
            int resultStatus,
            String failureReason,
            long operatorId,
            String operatorAccount) {
        jdbcTemplate.update(
                "INSERT INTO audit_login_log (id, operate_time, login_account, event_type, source_ip, "
                        + "result_status, failure_reason, operator_id, operator_account) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                id,
                LocalDateTime.parse(operateTime),
                loginAccount,
                eventType,
                sourceIp,
                resultStatus,
                failureReason,
                operatorId,
                operatorAccount);
    }

    protected String formatOperateTime(String localDateTimeText) {
        return LocalDateTime.parse(localDateTimeText)
                .atOffset(ZoneOffset.ofHours(8))
                .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
    }

    protected boolean hasCompatibleUtc8Offset(String text) {
        OffsetDateTime parsed = OffsetDateTime.parse(text);
        return parsed.getOffset().equals(ZoneOffset.ofHours(8));
    }

    private String pathWithQuery(String path, String query) {
        return query == null || query.isBlank() ? path : path + "?" + query;
    }
}
