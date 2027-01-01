package com.riccon.rbac.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import tools.jackson.databind.JsonNode;

/**
 * 安全策略查询/修改与密码策略联动接口集成测试，覆盖 AC-AUTH-02-01 至 AC-AUTH-02-04、AC-AUTH-02-19
 * 及 TC-AUTH-02-001/002/003/004/019/020/023/024/025/026 自动化测试标识。
 */
class AuthPolicyApiIT extends AbstractAuthPolicyIntegrationTest {

    private static final String ADMIN = "admin";
    private static final String SECOND_ADMIN = "admin2";
    private static final String PLAIN_USER = "lisi";

    @Test
    @Tag("AC-AUTH-02-02")
    void defaultSecurityPolicyReturnedBeforeFirstSave() {
        String token = loginWithPermissions(ADMIN, PERMISSION_VIEW);

        HttpResult result = getSecurityPolicy(token);

        assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().path("code").asInt()).isZero();
        assertThat(result.body().path("message").asText()).isEqualTo("success");
        assertDefaultPolicyData(result.body().path("data"), 0);
        assertThat(policyRowCount()).isZero();
        assertThat(operationAuditCount(9, 1)).isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM audit_operation_log", Integer.class))
                .as("查询成功不写操作审计")
                .isZero();
    }

    @Test
    @Tag("AC-AUTH-02-01")
    void updateSecurityPolicyPersistsAllNineValuesAndAudits() {
        String token = loginWithPermissions(ADMIN, PERMISSION_VIEW, PERMISSION_UPDATE);
        Map<String, Object> body = policyBody(10, 24, 3, 60, 20, 4, 3, 4, 10, 0);

        HttpResult updated = putSecurityPolicy(token, body, "IDEM-POL-001");

        assertThat(updated.status()).isEqualTo(200);
        assertThat(updated.body().path("code").asInt()).isZero();
        JsonNode data = updated.body().path("data");
        assertThat(data.path("passwordMinLength").asInt()).isEqualTo(10);
        assertThat(data.path("passwordMaxLength").asInt()).isEqualTo(24);
        assertThat(data.path("passwordRequiredCategories").asInt()).isEqualTo(3);
        assertThat(data.path("passwordExpireDays").asInt()).isEqualTo(60);
        assertThat(data.path("sessionIdleMinutes").asInt()).isEqualTo(20);
        assertThat(data.path("sessionAbsoluteHours").asInt()).isEqualTo(4);
        assertThat(data.path("captchaExpireMinutes").asInt()).isEqualTo(3);
        assertThat(data.path("loginFailThreshold").asInt()).isEqualTo(4);
        assertThat(data.path("loginLockMinutes").asInt()).isEqualTo(10);
        assertThat(data.path("version").asInt()).isEqualTo(1);
        assertThat(header(updated, "Idempotent-Replay")).isNull();

        HttpResult queried = getSecurityPolicy(token);
        assertThat(queried.status()).isEqualTo(200);
        assertThat(queried.body().path("code").asInt()).isZero();
        assertThat(queried.body().path("data")).isEqualTo(data);

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT policy_key, policy_value, version FROM auth_security_policy");
        assertThat(rows).hasSize(9);
        for (Map<String, Object> row : rows) {
            assertThat(((Number) row.get("version")).intValue()).isEqualTo(1);
        }
        Map<String, Integer> stored = new java.util.HashMap<>();
        for (Map<String, Object> row : rows) {
            stored.put(String.valueOf(row.get("policy_key")), ((Number) row.get("policy_value")).intValue());
        }
        assertThat(stored)
                .containsEntry("password_min_length", 10)
                .containsEntry("password_max_length", 24)
                .containsEntry("password_required_categories", 3)
                .containsEntry("password_expire_days", 60)
                .containsEntry("session_idle_minutes", 20)
                .containsEntry("session_absolute_hours", 4)
                .containsEntry("captcha_expire_minutes", 3)
                .containsEntry("login_fail_threshold", 4)
                .containsEntry("login_lock_minutes", 10);

        Map<String, Object> audit = jdbcTemplate.queryForMap(
                "SELECT module_type, operation_type, target_type, result_status, change_before, change_after, "
                        + "failure_reason, operator_account, source_ip FROM audit_operation_log "
                        + "WHERE operation_type = 9 AND result_status = 1 ORDER BY id DESC LIMIT 1");
        assertThat(((Number) audit.get("module_type")).intValue()).isEqualTo(1);
        assertThat(((Number) audit.get("operation_type")).intValue()).isEqualTo(9);
        assertThat(((Number) audit.get("target_type")).intValue()).isEqualTo(8);
        assertThat(((Number) audit.get("result_status")).intValue()).isEqualTo(1);
        assertThat(String.valueOf(audit.get("failure_reason"))).isEmpty();
        assertThat(String.valueOf(audit.get("operator_account"))).isEqualTo(ADMIN);
        assertThat(String.valueOf(audit.get("source_ip"))).isNotBlank();
        assertThat(String.valueOf(audit.get("change_before")))
                .contains("\"passwordMinLength\":8", "\"passwordMaxLength\":20", "\"passwordExpireDays\":90",
                        "\"loginFailThreshold\":5", "\"loginLockMinutes\":15", "\"version\":0");
        assertThat(String.valueOf(audit.get("change_after")))
                .contains("\"passwordMinLength\":10", "\"passwordMaxLength\":24", "\"passwordExpireDays\":60",
                        "\"loginFailThreshold\":4", "\"loginLockMinutes\":10", "\"version\":1");
        assertThat(operationAuditCount(9, 1)).isEqualTo(1);
    }

    @Test
    @Tag("AC-AUTH-02-01")
    void securityPolicyBoundaryValuesAcceptedAndVersionIncrements() {
        String token = loginWithPermissions(ADMIN, PERMISSION_VIEW, PERMISSION_UPDATE);
        Map<String, Object> lower = policyBody(6, 8, 2, 1, 5, 1, 1, 3, 1, 0);

        HttpResult first = putSecurityPolicy(token, lower, "IDEM-POL-BND-01");
        assertThat(first.status()).isEqualTo(200);
        assertThat(first.body().path("code").asInt()).isZero();
        assertThat(first.body().path("data").path("version").asInt()).isEqualTo(1);

        Map<String, Object> upper = policyBody(20, 32, 4, 365, 120, 24, 10, 10, 60, 1);
        HttpResult second = putSecurityPolicy(token, upper, "IDEM-POL-BND-02");
        assertThat(second.status()).isEqualTo(200);
        assertThat(second.body().path("code").asInt()).isZero();
        assertThat(second.body().path("data").path("passwordMinLength").asInt()).isEqualTo(20);
        assertThat(second.body().path("data").path("passwordMaxLength").asInt()).isEqualTo(32);
        assertThat(second.body().path("data").path("version").asInt()).isEqualTo(2);
        assertThat(operationAuditCount(9, 1)).isEqualTo(2);
    }

    @Test
    @Tag("AC-AUTH-02-03")
    void invalidSecurityPolicyRejectedKeepingPreviousValues() {
        String token = loginWithPermissions(ADMIN, PERMISSION_VIEW, PERMISSION_UPDATE);
        Map<String, Object> minGreaterThanMax = policyBody(21, 20, 3, 90, 30, 8, 5, 5, 15, 0);

        HttpResult first = putSecurityPolicy(token, minGreaterThanMax, "IDEM-POL-003A");
        assertThat(first.status()).isEqualTo(400);
        assertThat(first.body().path("code").asInt()).isEqualTo(110013);
        assertThat(first.body().path("message").asText()).contains("安全策略参数不合法")
                .contains("passwordMinLength")
                .contains("passwordMaxLength");
        assertThat(first.body().path("data").isNull()).isTrue();

        Map<String, Object> zeroExpire = policyBody(8, 20, 3, 0, 30, 8, 5, 5, 15, 0);
        HttpResult second = putSecurityPolicy(token, zeroExpire, "IDEM-POL-003B");
        assertThat(second.status()).isEqualTo(400);
        assertThat(second.body().path("code").asInt()).isEqualTo(110013);
        assertThat(second.body().path("message").asText()).contains("安全策略参数不合法")
                .contains("passwordExpireDays");
        assertThat(second.body().path("data").isNull()).isTrue();

        HttpResult queried = getSecurityPolicy(token);
        assertThat(queried.status()).isEqualTo(200);
        assertDefaultPolicyData(queried.body().path("data"), 0);
        assertThat(policyRowCount()).isZero();
        assertThat(operationAuditCount(9, 1)).isZero();
        assertThat(operationAuditCount(9, 2)).isEqualTo(2);
        List<Map<String, Object>> failures = jdbcTemplate.queryForList(
                "SELECT module_type, target_type, failure_reason, change_before, change_after "
                        + "FROM audit_operation_log WHERE operation_type = 9 AND result_status = 2 ORDER BY id");
        assertThat(failures).hasSize(2);
        for (Map<String, Object> failure : failures) {
            assertThat(((Number) failure.get("module_type")).intValue()).isEqualTo(1);
            assertThat(((Number) failure.get("target_type")).intValue()).isEqualTo(8);
            assertThat(String.valueOf(failure.get("change_before"))).isEmpty();
            assertThat(String.valueOf(failure.get("change_after"))).isEmpty();
        }
        assertThat(String.valueOf(failures.get(0).get("failure_reason"))).contains("安全策略参数不合法");
        assertThat(String.valueOf(failures.get(1).get("failure_reason"))).contains("passwordExpireDays");
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM platform_idempotency_record", Integer.class))
                .isZero();
    }

    @Test
    @Tag("AC-AUTH-02-04")
    void updateSecurityPolicyForbiddenWithoutPermission() {
        String updateToken = loginWithPermissions(ADMIN, PERMISSION_VIEW, PERMISSION_UPDATE);
        String lisiToken = loginWithPermissions(PLAIN_USER, PERMISSION_VIEW);
        Map<String, Object> body = policyBody(10, 24, 3, 60, 20, 4, 3, 4, 10, 0);

        HttpResult forbidden = putSecurityPolicy(lisiToken, body, "IDEM-POL-004A");

        assertThat(forbidden.status()).isEqualTo(403);
        assertThat(forbidden.body().path("code").asInt()).isEqualTo(100003);
        assertThat(forbidden.body().path("message").asText()).isEqualTo("无操作权限");
        assertThat(forbidden.body().path("data").isNull()).isTrue();
        assertThat(header(forbidden, "Idempotent-Replay")).isNull();
        assertThat(policyRowCount()).isZero();

        HttpResult queried = getSecurityPolicy(updateToken);
        assertThat(queried.status()).isEqualTo(200);
        assertDefaultPolicyData(queried.body().path("data"), 0);
        assertThat(operationAuditCount(9, 1)).isZero();

        Map<String, Object> failure = jdbcTemplate.queryForMap(
                "SELECT module_type, operation_type, target_type, result_status, failure_reason, "
                        + "change_before, change_after, operator_account "
                        + "FROM audit_operation_log WHERE operation_type = 9 AND result_status = 2 "
                        + "ORDER BY id DESC LIMIT 1");
        assertThat(((Number) failure.get("module_type")).intValue()).isEqualTo(1);
        assertThat(((Number) failure.get("operation_type")).intValue()).isEqualTo(9);
        assertThat(((Number) failure.get("target_type")).intValue()).isEqualTo(8);
        assertThat(((Number) failure.get("result_status")).intValue()).isEqualTo(2);
        assertThat(String.valueOf(failure.get("failure_reason"))).isEqualTo("无操作权限");
        assertThat(String.valueOf(failure.get("change_before"))).isEmpty();
        assertThat(String.valueOf(failure.get("change_after"))).isEmpty();
        assertThat(String.valueOf(failure.get("operator_account"))).isEqualTo(PLAIN_USER);
    }

    @Test
    @Tag("AC-AUTH-02-04")
    void querySecurityPolicyRequiresViewPermissionAndAuditsFailureWithoutSuccessAudit() {
        String viewToken = loginWithPermissions(ADMIN, PERMISSION_VIEW);
        String lisiToken = loginWithPermissions(PLAIN_USER);

        HttpResult forbidden = getSecurityPolicy(lisiToken);
        assertThat(forbidden.status()).isEqualTo(403);
        assertThat(forbidden.body().path("code").asInt()).isEqualTo(100003);
        assertThat(forbidden.body().path("message").asText()).isEqualTo("无操作权限");
        assertThat(forbidden.body().path("data").isNull()).isTrue();

        Map<String, Object> failure = jdbcTemplate.queryForMap(
                "SELECT module_type, operation_type, target_type, result_status, failure_reason, operator_account "
                        + "FROM audit_operation_log WHERE result_status = 2 ORDER BY id DESC LIMIT 1");
        assertThat(((Number) failure.get("module_type")).intValue()).isEqualTo(1);
        assertThat(((Number) failure.get("operation_type")).intValue()).isEqualTo(9);
        assertThat(((Number) failure.get("target_type")).intValue()).isEqualTo(8);
        assertThat(String.valueOf(failure.get("failure_reason"))).isEqualTo("无操作权限");
        assertThat(String.valueOf(failure.get("operator_account"))).isEqualTo(PLAIN_USER);

        HttpResult success = getSecurityPolicy(viewToken);
        assertThat(success.status()).isEqualTo(200);
        assertDefaultPolicyData(success.body().path("data"), 0);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM audit_operation_log", Integer.class))
                .as("查询成功不写操作审计且失败审计仅一条")
                .isEqualTo(1);
    }

    @Test
    @Tag("AC-AUTH-02-01")
    void securityPolicyStaleVersionConflict() {
        String admin1 = loginWithPermissions(ADMIN, PERMISSION_VIEW, PERMISSION_UPDATE);
        String admin2 = loginWithPermissions(SECOND_ADMIN, PERMISSION_VIEW, PERMISSION_UPDATE);

        HttpResult firstSave = putSecurityPolicy(admin1, policyBody(9, 20, 3, 90, 30, 8, 5, 5, 15, 0),
                "IDEM-POL-023A");
        assertThat(firstSave.status()).isEqualTo(200);
        assertThat(firstSave.body().path("data").path("version").asInt()).isEqualTo(1);

        HttpResult secondSave = putSecurityPolicy(admin2, policyBody(11, 20, 3, 90, 30, 8, 5, 5, 15, 1),
                "IDEM-POL-023B");
        assertThat(secondSave.status()).isEqualTo(200);
        assertThat(secondSave.body().path("data").path("version").asInt()).isEqualTo(2);

        HttpResult stale = putSecurityPolicy(admin1, policyBody(12, 20, 3, 90, 30, 8, 5, 5, 15, 1),
                "IDEM-POL-023C");

        assertThat(stale.status()).isEqualTo(409);
        assertThat(stale.body().path("code").asInt()).isEqualTo(100005);
        assertThat(stale.body().path("message").asText()).isEqualTo("资源状态冲突");
        assertThat(stale.body().path("data").isNull()).isTrue();

        HttpResult queried = getSecurityPolicy(admin1);
        assertThat(queried.status()).isEqualTo(200);
        assertThat(queried.body().path("data").path("passwordMinLength").asInt()).isEqualTo(11);
        assertThat(queried.body().path("data").path("version").asInt()).isEqualTo(2);
        assertThat(operationAuditCount(9, 1)).isEqualTo(2);
        assertThat(operationAuditCount(9, 2)).isEqualTo(1);
        Map<String, Object> failure = jdbcTemplate.queryForMap(
                "SELECT failure_reason, change_before, change_after FROM audit_operation_log "
                        + "WHERE operation_type = 9 AND result_status = 2 ORDER BY id DESC LIMIT 1");
        assertThat(String.valueOf(failure.get("failure_reason"))).isEqualTo("资源状态冲突");
        assertThat(String.valueOf(failure.get("change_before"))).isEmpty();
        assertThat(String.valueOf(failure.get("change_after"))).isEmpty();
    }

    @Test
    @Tag("AC-AUTH-02-01")
    void securityPolicyMissingIdempotencyKeyRejected() {
        String token = loginWithPermissions(ADMIN, PERMISSION_VIEW, PERMISSION_UPDATE);

        HttpResult result = putSecurityPolicy(token, defaultPolicyBody(0), null);

        assertThat(result.status()).isEqualTo(400);
        assertThat(result.body().path("code").asInt()).isEqualTo(100001);
        assertThat(result.body().path("message").asText()).isEqualTo("请求参数不合法");
        assertThat(result.body().path("data").isNull()).isTrue();

        HttpResult queried = getSecurityPolicy(token);
        assertThat(queried.status()).isEqualTo(200);
        assertDefaultPolicyData(queried.body().path("data"), 0);
        assertThat(policyRowCount()).isZero();
        assertThat(operationAuditCount(9, 1)).isZero();
        assertThat(operationAuditCount(9, 2)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT failure_reason FROM audit_operation_log WHERE operation_type = 9 AND result_status = 2",
                String.class)).isEqualTo("请求参数不合法");
    }

    @Test
    @Tag("AC-AUTH-02-01")
    void securityPolicyMissingFieldOrWrongTypeRejected() {
        String token = loginWithPermissions(ADMIN, PERMISSION_VIEW, PERMISSION_UPDATE);
        Map<String, Object> missingField = defaultPolicyBody(0);
        missingField.remove("passwordMinLength");

        HttpResult missing = putSecurityPolicy(token, missingField, "IDEM-POL-025A");
        assertThat(missing.status()).isEqualTo(400);
        assertThat(missing.body().path("code").asInt()).isEqualTo(100001);
        assertThat(missing.body().path("message").asText()).isEqualTo("请求参数不合法");
        assertThat(missing.body().path("data").isNull()).isTrue();

        Map<String, Object> wrongType = defaultPolicyBody(0);
        wrongType.put("passwordMaxLength", "twenty");
        HttpResult typeError = putSecurityPolicy(token, wrongType, "IDEM-POL-025B");
        assertThat(typeError.status()).isEqualTo(400);
        assertThat(typeError.body().path("code").asInt()).isEqualTo(100001);
        assertThat(typeError.body().path("message").asText()).isEqualTo("请求参数不合法");
        assertThat(typeError.body().path("data").isNull()).isTrue();

        HttpResult queried = getSecurityPolicy(token);
        assertThat(queried.status()).isEqualTo(200);
        assertDefaultPolicyData(queried.body().path("data"), 0);
        assertThat(policyRowCount()).isZero();
        assertThat(operationAuditCount(9, 1)).isZero();
        assertThat(operationAuditCount(9, 2)).isEqualTo(2);
    }

    @Test
    @Tag("AC-AUTH-02-01")
    void securityPolicyIdempotencyMatrix() {
        String admin1 = loginWithPermissions(ADMIN, PERMISSION_VIEW, PERMISSION_UPDATE);
        String admin2 = loginWithPermissions(SECOND_ADMIN, PERMISSION_VIEW, PERMISSION_UPDATE);
        String key = "IDEM-POL-026";
        Map<String, Object> originalBody = policyBody(9, 20, 3, 90, 30, 8, 5, 5, 15, 0);

        HttpResult first = putSecurityPolicy(admin1, originalBody, key);
        assertThat(first.status()).isEqualTo(200);
        assertThat(first.body().path("code").asInt()).isZero();
        assertThat(first.body().path("data").path("passwordMinLength").asInt()).isEqualTo(9);
        assertThat(first.body().path("data").path("version").asInt()).isEqualTo(1);
        assertThat(header(first, "Idempotent-Replay")).isNull();

        HttpResult replay = putSecurityPolicy(admin1, originalBody, key);
        assertThat(replay.status()).isEqualTo(200);
        assertThat(replay.body().path("code").asInt()).isZero();
        assertThat(replay.body().path("data")).isEqualTo(first.body().path("data"));
        assertThat(header(replay, "Idempotent-Replay")).isEqualTo("true");

        Map<String, Object> changedBody = policyBody(9, 20, 4, 90, 30, 8, 5, 5, 15, 0);
        HttpResult changed = putSecurityPolicy(admin1, changedBody, key);
        assertThat(changed.status()).isEqualTo(409);
        assertThat(changed.body().path("code").asInt()).isEqualTo(100006);
        assertThat(changed.body().path("message").asText()).isEqualTo("幂等键对应的请求参数不一致");
        assertThat(changed.body().path("data").isNull()).isTrue();
        assertThat(header(changed, "Idempotent-Replay")).isNull();

        HttpResult crossUser = putSecurityPolicy(admin2, policyBody(9, 20, 3, 90, 30, 8, 5, 5, 15, 1), key);
        assertThat(crossUser.status()).isEqualTo(409);
        assertThat(crossUser.body().path("code").asInt()).isEqualTo(100006);
        assertThat(crossUser.body().path("message").asText()).isEqualTo("幂等键对应的请求参数不一致");
        assertThat(crossUser.body().path("data").isNull()).isTrue();
        assertThat(header(crossUser, "Idempotent-Replay")).isNull();

        HttpResult queried = getSecurityPolicy(admin1);
        assertThat(queried.status()).isEqualTo(200);
        assertThat(queried.body().path("data").path("passwordMinLength").asInt()).isEqualTo(9);
        assertThat(queried.body().path("data").path("passwordRequiredCategories").asInt()).isEqualTo(3);
        assertThat(queried.body().path("data").path("version").asInt()).isEqualTo(1);
        assertThat(operationAuditCount(9, 1)).isEqualTo(1);
        assertThat(operationAuditCount(9, 2)).isEqualTo(2);
    }

    @Test
    @Tag("AC-AUTH-02-19")
    void savedThresholdFourLocksFifthLogin() {
        String adminToken = loginWithPermissions(ADMIN, PERMISSION_VIEW, PERMISSION_UPDATE);
        HttpResult saved = putSecurityPolicy(adminToken, policyBody(8, 20, 3, 90, 30, 8, 5, 4, 15, 0),
                "IDEM-POL-019");
        assertThat(saved.status()).isEqualTo(200);
        assertThat(saved.body().path("code").asInt()).isZero();
        assertThat(saved.body().path("data").path("loginFailThreshold").asInt()).isEqualTo(4);
        assertThat(saved.body().path("data").path("version").asInt()).isEqualTo(1);

        String validPassword = newTestPassword();
        String wrongPassword = newTestPassword();
        long userId = seedEnabledUser("usera", "用户A", validPassword);
        for (int attempt = 1; attempt <= 4; attempt++) {
            String captchaId = issueCaptchaData().path("captchaId").asText();
            HttpResult failure = login("usera", wrongPassword, captchaId, FIXED_CAPTCHA_CODE);
            assertThat(failure.status()).isEqualTo(401);
            assertThat(failure.body().path("code").asInt()).isEqualTo(110002);
            assertThat(jdbcTemplate.queryForObject(
                    "SELECT failed_attempt_count FROM auth_credential WHERE user_id = ?",
                    Integer.class, userId)).isEqualTo(attempt);
        }
        LocalDateTime expectedLockUntil = nowLocal().plusMinutes(15);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT lock_until_time FROM auth_credential WHERE user_id = ?",
                LocalDateTime.class, userId)).isEqualTo(expectedLockUntil);

        String fifthCaptchaId = issueCaptchaData().path("captchaId").asText();
        HttpResult fifth = login("usera", validPassword, fifthCaptchaId, FIXED_CAPTCHA_CODE);

        assertThat(fifth.status()).isEqualTo(401);
        assertThat(fifth.body().path("code").asInt()).isEqualTo(110004);
        assertThat(fifth.body().path("message").asText()).contains("账号已锁定");
        assertThat(fifth.body().path("data").isNull()).isTrue();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM auth_session WHERE user_id = ?", Integer.class, userId)).isZero();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT lock_until_time FROM auth_credential WHERE user_id = ?",
                LocalDateTime.class, userId)).isEqualTo(expectedLockUntil);
    }

    @Test
    @Tag("AC-AUTH-02-19")
    void savedIdleTwentyMinutesRejectsAccessAfterTwentyOneMinutes() {
        String adminToken = loginWithPermissions(ADMIN, PERMISSION_VIEW, PERMISSION_UPDATE);
        HttpResult saved = putSecurityPolicy(adminToken, policyBody(8, 20, 3, 90, 20, 8, 5, 5, 15, 0),
                "IDEM-POL-020");
        assertThat(saved.status()).isEqualTo(200);
        assertThat(saved.body().path("code").asInt()).isZero();
        assertThat(saved.body().path("data").path("sessionIdleMinutes").asInt()).isEqualTo(20);
        assertThat(saved.body().path("data").path("version").asInt()).isEqualTo(1);

        String password = newTestPassword();
        long userId = seedEnabledUser("userb", "用户B", password);
        grantPermissions(userId, "ROLE_USERB", "sys:test:query");
        String token = loginAndGetToken("userb", password);
        assertThat(token).isNotBlank();

        clock.advance(Duration.ofMinutes(21));
        HttpResult protectedResult = getJson("/v1/platform-probe/query", token, null);
        HttpResult sessionResult = getJson("/v1/auth/session", token, null);

        assertThat(protectedResult.status()).isEqualTo(401);
        assertThat(protectedResult.body().path("code").asInt()).isEqualTo(100002);
        assertThat(protectedResult.body().path("message").asText()).isEqualTo("未认证或凭证已过期");
        assertThat(protectedResult.body().path("data").isNull()).isTrue();
        assertThat(sessionResult.status()).isEqualTo(401);
        assertThat(sessionResult.body().path("code").asInt()).isEqualTo(100002);

        Map<String, Object> session = jdbcTemplate.queryForMap(
                "SELECT session_status, invalid_time FROM auth_session WHERE user_id = ?", userId);
        assertThat(((Number) session.get("session_status")).intValue()).isEqualTo(2);
        assertThat(session.get("invalid_time")).isNotNull();
    }
}
