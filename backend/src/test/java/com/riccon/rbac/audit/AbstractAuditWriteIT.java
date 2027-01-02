package com.riccon.rbac.audit;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.riccon.rbac.platform.AbstractIntegrationTest.HttpResult;

import tools.jackson.databind.JsonNode;

/**
 * 审计记录与查询集成测试公共用例：覆盖 AC-AUDIT-01-01 至 04、06、07、15、16、18。
 */
abstract class AbstractAuditWriteIT extends AbstractAuditIntegrationTest {

    @Test
    @Tag("AC-AUDIT-01-01")
    void loginSuccessWritesCompleteLoginLog() {
        seedEnabledUser("zhangsan", "张三", PWD_VALID_8);
        String captchaId = issueCaptchaData().path("captchaId").asText();
        HttpResult loginResult = login("zhangsan", PWD_VALID_8, captchaId, FIXED_CAPTCHA_CODE);
        assertThat(loginResult.status()).isEqualTo(200);
        assertThat(loginResult.body().path("code").asInt()).isZero();
        assertThat(loginResult.body().path("data").path("token").asText()).isNotBlank();
        String admin = loginAuditAdmin("admin", PERM_AUDIT_QUERY);

        HttpResult result = getLoginLogs(admin, "loginAccount=zhangsan&eventType=LOGIN_SUCCESS&pageSize=20");

        assertThat(result.status()).as(result.rawBody()).isEqualTo(200);
        assertThat(result.body().path("code").asInt()).isZero();
        assertThat(result.body().path("message").asText()).isEqualTo("success");
        JsonNode data = result.body().path("data");
        assertThat(data.path("total").asInt()).isEqualTo(1);
        assertThat(data.path("totalCapped").asBoolean()).isFalse();
        JsonNode item = data.path("list").get(0);
        assertThat(item.path("loginAccount").asText()).isEqualTo("z***n");
        assertThat(item.path("eventType").asText()).isEqualTo("LOGIN_SUCCESS");
        assertThat(item.path("resultStatus").asText()).isEqualTo("SUCCESS");
        assertThat(hasCompatibleUtc8Offset(item.path("operateTime").asText())).isTrue();
        assertThat(item.path("sourceIp").asText()).isNotBlank();
        assertThat(item.path("failureReason").asText()).isEmpty();
        assertThat(item.path("operatorId").asText()).isEqualTo("0");
        assertThat(item.path("operatorAccount").asText()).isEmpty();
        assertThat(item.path("logId").asText()).matches("^[1-9][0-9]*$");
    }

    @Test
    @Tag("AC-AUDIT-01-02")
    void loginFailureWritesPasswordErrorReason() {
        seedEnabledUser("zhangsan", "张三", PWD_VALID_8);
        String captchaId = issueCaptchaData().path("captchaId").asText();
        HttpResult loginResult = login("zhangsan", PWD_WRONG_8, captchaId, FIXED_CAPTCHA_CODE);
        assertThat(loginResult.status()).isEqualTo(401);
        assertThat(loginResult.body().path("code").asInt()).isEqualTo(110002);
        String admin = loginAuditAdmin("admin", PERM_AUDIT_QUERY);

        HttpResult result = getLoginLogs(
                admin, "loginAccount=zhangsan&resultStatus=FAILURE&eventType=LOGIN_FAILURE&pageSize=20");

        assertThat(result.status()).as(result.rawBody()).isEqualTo(200);
        JsonNode data = result.body().path("data");
        assertThat(data.path("total").asInt()).isEqualTo(1);
        JsonNode item = data.path("list").get(0);
        assertThat(item.path("eventType").asText()).isEqualTo("LOGIN_FAILURE");
        assertThat(item.path("resultStatus").asText()).isEqualTo("FAILURE");
        assertThat(item.path("failureReason").asText()).isEqualTo("密码错误");
        assertThat(item.path("loginAccount").asText()).isEqualTo("z***n");
        assertThat(item.path("sourceIp").asText()).isNotBlank();
        assertThat(result.rawBody()).doesNotContain(PWD_WRONG_8, PWD_VALID_8);
    }

    @Test
    @Tag("AC-AUDIT-01-03")
    void logoutWritesLogoutLoginLog() {
        seedEnabledUser("zhangsan", "张三", PWD_VALID_8);
        String token = loginToken("zhangsan", PWD_VALID_8);
        HttpResult logout = request("POST", "/v1/auth/logout", null, token, null);
        assertThat(logout.status()).as(logout.rawBody()).isEqualTo(200);
        assertThat(logout.body().path("code").asInt()).isZero();
        assertThat(logout.body().path("data").isNull()).isTrue();
        String admin = loginAuditAdmin("admin", PERM_AUDIT_QUERY);

        HttpResult result = getLoginLogs(admin, "loginAccount=zhangsan&eventType=LOGOUT&pageSize=20");

        assertThat(result.status()).as(result.rawBody()).isEqualTo(200);
        JsonNode data = result.body().path("data");
        assertThat(data.path("total").asInt()).isEqualTo(1);
        JsonNode item = data.path("list").get(0);
        assertThat(item.path("eventType").asText()).isEqualTo("LOGOUT");
        assertThat(item.path("resultStatus").asText()).isEqualTo("SUCCESS");
        assertThat(item.path("loginAccount").asText()).isEqualTo("z***n");
        assertThat(hasCompatibleUtc8Offset(item.path("operateTime").asText())).isTrue();
        assertThat(item.path("sourceIp").asText()).isNotBlank();
    }

    @Test
    @Tag("AC-AUDIT-01-03")
    void forceOfflineWritesLoginLogAndOperationAudit() {
        long targetId = seedEnabledUser("zhangsan", "张三", PWD_VALID_8);
        loginToken("zhangsan", PWD_VALID_8);
        long adminId = seedAdmin("admin", PWD_VALID_8, 1L, 1, false,
                PERM_AUDIT_QUERY, PERM_SESSION_FORCE_LOGOUT);
        String admin = loginToken("admin", PWD_VALID_8);

        HttpResult forced = request("POST", "/v1/auth/force-offline",
                Map.of("userId", String.valueOf(targetId)), admin, idempotency("IDEM-AUDIT-FORCE-001"));

        assertThat(forced.status()).as(forced.rawBody()).isEqualTo(200);
        assertThat(forced.body().path("code").asInt()).isZero();
        HttpResult loginLogs = getLoginLogs(admin, "loginAccount=zhangsan&eventType=FORCE_LOGOUT&pageSize=20");
        assertThat(loginLogs.status()).isEqualTo(200);
        JsonNode loginData = loginLogs.body().path("data");
        assertThat(loginData.path("total").asInt()).isEqualTo(1);
        JsonNode loginItem = loginData.path("list").get(0);
        assertThat(loginItem.path("eventType").asText()).isEqualTo("FORCE_LOGOUT");
        assertThat(loginItem.path("resultStatus").asText()).isEqualTo("SUCCESS");
        assertThat(loginItem.path("loginAccount").asText()).isEqualTo("z***n");
        assertThat(loginItem.path("operatorId").asText()).isEqualTo(String.valueOf(adminId));
        assertThat(loginItem.path("operatorAccount").asText()).isEqualTo("a***n");
        assertThat(loginItem.path("sourceIp").asText()).isNotBlank();

        HttpResult operationLogs = getOperationLogs(
                admin, "moduleType=AUTH&operationType=FORCE_LOGOUT&pageSize=20");
        assertThat(operationLogs.status()).isEqualTo(200);
        JsonNode opData = operationLogs.body().path("data");
        assertThat(opData.path("total").asInt()).isEqualTo(1);
        JsonNode opItem = opData.path("list").get(0);
        assertThat(opItem.path("targetType").asText()).isEqualTo("USER");
        assertThat(opItem.path("targetId").asText()).isEqualTo(String.valueOf(targetId));
        assertThat(opItem.path("resultStatus").asText()).isEqualTo("SUCCESS");
        assertThat(opItem.path("operatorAccount").asText()).isEqualTo("a***n");
        assertThat(opItem.path("sourceIp").asText()).isNotBlank();
    }

    @Test
    @Tag("AC-AUDIT-01-04")
    void createUserWritesOperationAuditWithAfterValue() {
        String admin = loginAuditAdmin("admin", "sys:user:create", PERM_AUDIT_QUERY);
        HttpResult created = createUser(admin, createUserBody(
                "test_audit_005", "测试用户", "1", List.of(), PWD_VALID_8), "IDEM-AUDIT-CREATE-001");
        assertThat(created.status()).as(created.rawBody()).isEqualTo(200);
        assertThat(created.body().path("code").asInt()).isZero();
        long userId = created.body().path("data").path("userId").asLong();

        HttpResult result = getOperationLogs(admin, "moduleType=USER&operationType=CREATE&pageSize=20");

        assertThat(result.status()).as(result.rawBody()).isEqualTo(200);
        JsonNode data = result.body().path("data");
        assertThat(data.path("total").asInt()).isEqualTo(1);
        JsonNode item = data.path("list").get(0);
        assertThat(item.path("operatorAccount").asText()).isEqualTo("a***n");
        assertThat(item.path("moduleType").asText()).isEqualTo("USER");
        assertThat(item.path("operationType").asText()).isEqualTo("CREATE");
        assertThat(item.path("targetType").asText()).isEqualTo("USER");
        assertThat(item.path("targetId").asText()).isEqualTo(String.valueOf(userId));
        assertThat(item.path("resultStatus").asText()).isEqualTo("SUCCESS");
        assertThat(item.path("sourceIp").asText()).isNotBlank();
        assertThat(hasCompatibleUtc8Offset(item.path("operateTime").asText())).isTrue();
        assertThat(item.path("changeAfter").asText())
                .contains("\"loginAccount\":\"t***5\"")
                .contains("\"realName\":\"测***\"")
                .doesNotContain("Abcd1234")
                .doesNotContainIgnoringCase("password");
        assertThat(item.path("failureReason").asText()).isEmpty();
    }

    @Test
    @Tag("AC-AUDIT-01-06")
    void passwordResetPolicyChangeAndBothChangePasswordAuditedWithoutSecrets() {
        String admin = loginAuditAdmin("admin",
                "sys:user:reset-password", PERM_POLICY_VIEW, PERM_POLICY_UPDATE, PERM_AUDIT_QUERY);
        long targetId = seedUserSimple("targetuser", "目标用户", 1, PWD_OLD_VALID);
        long normalUserId = seedUserSimple("normaluser", "普通用户", 1, PWD_OLD_VALID);
        long forceUserId = seedUserSimple("forceuser", "强制用户", 1, PWD_TEMP_VALID);
        markPasswordChangeRequired(forceUserId);
        String normalToken = loginToken("normaluser", PWD_OLD_VALID);
        String forceToken = loginToken("forceuser", PWD_TEMP_VALID);

        assertThat(resetPassword(admin, targetId, PWD_TEMP_VALID, 0, "IDEM-AUDIT-RESET-001").status())
                .isEqualTo(200);
        HttpResult policy = putSecurityPolicy(admin, policyBody(9, 0), "IDEM-AUDIT-POLICY-001");
        assertThat(policy.status()).as(policy.rawBody()).isEqualTo(200);
        assertThat(changeOwnPassword(normalToken, PWD_OLD_VALID, PWD_NEW_VALID, PWD_NEW_VALID,
                "IDEM-AUDIT-CHANGE-001").status()).isEqualTo(200);
        assertThat(changeOwnPassword(forceToken, PWD_TEMP_VALID, PWD_NEW_VALID, PWD_NEW_VALID,
                "IDEM-AUDIT-CHANGE-002").status()).isEqualTo(200);

        HttpResult result = getOperationLogs(admin, "pageSize=200");
        assertThat(result.status()).isEqualTo(200);
        JsonNode list = result.body().path("data").path("list");
        int resetCount = countType(list, "RESET_PASSWORD");
        int policyCount = countType(list, "UPDATE_SECURITY_POLICY");
        int changeCount = countType(list, "CHANGE_PASSWORD");
        assertThat(resetCount).isEqualTo(1);
        assertThat(policyCount).isEqualTo(1);
        assertThat(changeCount).isEqualTo(2);
        JsonNode policyItem = singleType(list, "UPDATE_SECURITY_POLICY");
        assertThat(policyItem.path("changeBefore").asText()).contains("\"passwordMinLength\":8");
        assertThat(policyItem.path("changeAfter").asText()).contains("\"passwordMinLength\":9");
        assertThat(result.rawBody())
                .doesNotContain(PWD_OLD_VALID, PWD_TEMP_VALID, PWD_NEW_VALID, BcryptLike.MARKER)
                .doesNotContain("\"oldPassword\"").doesNotContain("\"newPassword\"")
                .doesNotContain("$2a$").doesNotContain("$2b$");
        assertThat(normalUserId).isPositive();
        assertThat(forceUserId).isPositive();
    }

    @Test
    @Tag("AC-AUDIT-01-07")
    void failedDeleteRootDeptWritesFailureAudit() {
        String admin = loginAuditAdmin("admin", PERM_DEPT_DELETE, PERM_AUDIT_QUERY);
        HttpResult deleted = request("DELETE", "/v1/depts/1?version=0", null, admin,
                idempotency("IDEM-AUDIT-DEPT-001"));
        assertError(deleted, 409, 150004, "根部门不可删除");

        HttpResult result = getOperationLogs(
                admin, "moduleType=DEPT&operationType=DELETE&resultStatus=FAILURE&pageSize=20");
        assertThat(result.status()).isEqualTo(200);
        JsonNode data = result.body().path("data");
        assertThat(data.path("total").asInt()).isEqualTo(1);
        JsonNode item = data.path("list").get(0);
        assertThat(item.path("moduleType").asText()).isEqualTo("DEPT");
        assertThat(item.path("operationType").asText()).isEqualTo("DELETE");
        assertThat(item.path("targetType").asText()).isEqualTo("DEPT");
        assertThat(item.path("targetId").asText()).isEqualTo("1");
        assertThat(item.path("resultStatus").asText()).isEqualTo("FAILURE");
        assertThat(item.path("failureReason").asText()).isEqualTo("根部门不可删除");
        assertThat(item.path("operatorAccount").asText()).isEqualTo("a***n");
        assertThat(item.path("sourceIp").asText()).isNotBlank();
    }

    @Test
    @Tag("AC-AUDIT-01-15")
    void logsContainNoPasswordHashOrCaptchaValues() {
        long userId = seedEnabledUser("zhangsan", "张三", PWD_VALID_8);
        String firstCaptcha = issueCaptchaData().path("captchaId").asText();
        assertThat(login("zhangsan", PWD_WRONG_8, firstCaptcha, FIXED_CAPTCHA_CODE).status()).isEqualTo(401);
        String secondCaptcha = issueCaptchaData().path("captchaId").asText();
        assertThat(login("zhangsan", PWD_VALID_8, secondCaptcha, FIXED_CAPTCHA_CODE).status()).isEqualTo(200);
        String admin = loginAuditAdmin("admin", PERM_AUDIT_QUERY);

        HttpResult loginLogs = getLoginLogs(admin, "pageSize=200");
        HttpResult operationLogs = getOperationLogs(admin, "pageSize=200");

        assertThat(loginLogs.status()).isEqualTo(200);
        assertThat(operationLogs.status()).isEqualTo(200);
        String hash = jdbcTemplate.queryForObject(
                "SELECT password_hash FROM auth_credential WHERE user_id = ?", String.class, userId);
        assertThat(loginLogs.rawBody())
                .doesNotContain(PWD_VALID_8, PWD_WRONG_8, FIXED_CAPTCHA_CODE, hash, "$2a$", "$2b$");
        assertThat(operationLogs.rawBody())
                .doesNotContain(PWD_VALID_8, PWD_WRONG_8, FIXED_CAPTCHA_CODE, hash, "$2a$", "$2b$");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_login_log WHERE failure_reason = '密码错误'", Integer.class))
                .isEqualTo(1);
    }

    @Test
    @Tag("AC-AUDIT-01-16")
    void viewUserFullInfoWritesViewAudit() {
        long userId = seedEnabledUser("zhangsan", "张三", PWD_VALID_8);
        String secAdmin = loginSensitiveAdmin("secadmin", PERM_AUDIT_QUERY);
        HttpResult fullInfo = fullInfo(secAdmin, userId);
        assertThat(fullInfo.status()).as(fullInfo.rawBody()).isEqualTo(200);
        assertThat(fullInfo.body().path("data").path("realName").asText()).isEqualTo("张三");
        assertThat(fullInfo.body().path("data").path("loginAccount").asText()).isEqualTo("zhangsan");

        HttpResult result = getOperationLogs(
                secAdmin, "moduleType=USER&operationType=VIEW_FULL_INFO&resultStatus=SUCCESS&pageSize=20");
        assertThat(result.status()).isEqualTo(200);
        JsonNode data = result.body().path("data");
        assertThat(data.path("total").asInt()).isEqualTo(1);
        JsonNode item = data.path("list").get(0);
        assertThat(item.path("moduleType").asText()).isEqualTo("USER");
        assertThat(item.path("operationType").asText()).isEqualTo("VIEW_FULL_INFO");
        assertThat(item.path("targetType").asText()).isEqualTo("USER");
        assertThat(item.path("targetId").asText()).isEqualTo(String.valueOf(userId));
        assertThat(item.path("resultStatus").asText()).isEqualTo("SUCCESS");
        assertThat(item.path("operatorAccount").asText()).isEqualTo("s***n");
        assertThat(item.path("sourceIp").asText()).isNotBlank();
    }

    @Test
    @Tag("AC-AUDIT-01-18")
    void adminWithoutSensitivePermissionViewUserFullInfoForbiddenAndAudited() {
        long userId = seedEnabledUser("zhangsan", "张三", PWD_VALID_8);
        String normalAdmin = loginAuditAdmin("normaladmin", PERM_AUDIT_QUERY);
        HttpResult fullInfo = fullInfo(normalAdmin, userId);
        assertError(fullInfo, 403, 100003, "无操作权限");
        assertThat(fullInfo.rawBody()).doesNotContain("张三", "zhangsan");

        HttpResult result = getOperationLogs(
                normalAdmin, "moduleType=USER&operationType=VIEW_FULL_INFO&resultStatus=FAILURE&pageSize=20");
        assertThat(result.status()).isEqualTo(200);
        JsonNode data = result.body().path("data");
        assertThat(data.path("total").asInt()).isEqualTo(1);
        JsonNode item = data.path("list").get(0);
        assertThat(item.path("targetType").asText()).isEqualTo("USER");
        assertThat(item.path("targetId").asText()).isEqualTo(String.valueOf(userId));
        assertThat(item.path("resultStatus").asText()).isEqualTo("FAILURE");
        assertThat(item.path("failureReason").asText()).contains("无权限");
        assertThat(item.path("operatorAccount").asText()).isEqualTo("n***n");
    }

    private int countType(JsonNode list, String operationType) {
        int count = 0;
        for (JsonNode node : list) {
            if (operationType.equals(node.path("operationType").asText())) {
                count++;
            }
        }
        return count;
    }

    private JsonNode singleType(JsonNode list, String operationType) {
        for (JsonNode node : list) {
            if (operationType.equals(node.path("operationType").asText())) {
                return node;
            }
        }
        throw new AssertionError("缺少操作类型 " + operationType);
    }

    private static final class BcryptLike {
        static final String MARKER = "$2a$";
    }
}
