package com.riccon.rbac.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import tools.jackson.databind.JsonNode;

/**
 * 新增用户初始密码按当前安全策略校验的接口集成测试（TC-AUTH-02-005 至 TC-AUTH-02-009，由 AuthPolicyApiIT 继承执行）。
 */
abstract class AbstractPasswordCreationPolicyIT extends AbstractAuthPolicyIntegrationTest {

    private static final String ADMIN = "admin";

    @Test
    @Tag("AC-AUTH-02-05")
    void createUserWithValidEightCharPasswordSucceeds() {
        String adminToken = loginWithPermissions(ADMIN, PERM_CREATE, PERM_LIST);
        Map<String, Object> body =
                createUserBody("test_auth02005", "测试五", "1", List.of(), "Abcd1234");

        HttpResult created = createUserAs(adminToken, body, "IDEM-AUTH-02005");

        assertThat(created.status()).isEqualTo(200);
        assertThat(created.body().path("code").asInt()).isZero();
        assertThat(created.body().path("message").asText()).isEqualTo("success");
        String userId = created.body().path("data").path("userId").asText();
        assertThat(userId).isNotBlank();
        assertThat(created.body().path("data").path("version").asInt()).isZero();

        HttpResult listed = getJson("/v1/users?loginAccount=test_auth02005", adminToken, null);
        assertThat(listed.status()).isEqualTo(200);
        assertThat(listed.body().path("code").asInt()).isZero();
        JsonNode list = listed.body().path("data").path("list");
        assertThat(list.size()).isEqualTo(1);
        assertThat(list.get(0).path("userId").asText()).isEqualTo(userId);
        assertThat(list.get(0).path("enableStatus").asText()).isEqualTo("ENABLED");
        assertThat(list.get(0).path("loginAccount").asText()).isEqualTo("t***5");
        assertThat(list.get(0).path("realName").asText()).isEqualTo("测**");

        Map<String, Object> audit = jdbcTemplate.queryForMap(
                "SELECT module_type, operation_type, target_type, result_status, change_before, change_after, "
                        + "extra_info, failure_reason FROM audit_operation_log "
                        + "WHERE module_type = 2 AND operation_type = 1 AND target_id = ? ORDER BY id DESC LIMIT 1",
                userId);
        assertThat(((Number) audit.get("module_type")).intValue()).isEqualTo(2);
        assertThat(((Number) audit.get("operation_type")).intValue()).isEqualTo(1);
        assertThat(((Number) audit.get("target_type")).intValue()).isEqualTo(1);
        assertThat(((Number) audit.get("result_status")).intValue()).isEqualTo(1);
        String auditText = String.join("|",
                String.valueOf(audit.get("change_before")),
                String.valueOf(audit.get("change_after")),
                String.valueOf(audit.get("extra_info")),
                String.valueOf(audit.get("failure_reason")));
        assertThat(auditText).doesNotContain("Abcd1234").doesNotContainIgnoringCase("password");
    }

    @Test
    @Tag("AC-AUTH-02-06")
    void createUserWithSixCharPasswordRejectedTooShort() {
        String adminToken = loginWithPermissions(ADMIN, PERM_CREATE);
        Map<String, Object> body =
                createUserBody("test_auth02006", "测试六", "1", List.of(), "Abc123");

        HttpResult result = createUserAs(adminToken, body, "IDEM-AUTH-02006");

        assertThat(result.status()).isEqualTo(400);
        assertThat(result.body().path("code").asInt()).isEqualTo(110008);
        assertThat(result.body().path("message").asText()).isEqualTo("密码长度不满足要求");
        assertThat(result.body().path("data").isNull()).isTrue();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_account WHERE login_account = 'test_auth02006'", Integer.class))
                .isZero();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM auth_credential c JOIN user_account u ON u.id = c.user_id "
                        + "WHERE u.login_account = 'test_auth02006'", Integer.class))
                .isZero();
    }

    @Test
    @Tag("AC-AUTH-02-07")
    void createUserWithLowercaseOnlyPasswordRejectedCategories() {
        String adminToken = loginWithPermissions(ADMIN, PERM_CREATE);
        Map<String, Object> body =
                createUserBody("test_auth02007", "测试七", "1", List.of(), "abcdefgh");

        HttpResult result = createUserAs(adminToken, body, "IDEM-AUTH-02007");

        assertThat(result.status()).isEqualTo(400);
        assertThat(result.body().path("code").asInt()).isEqualTo(110010);
        assertThat(result.body().path("message").asText()).isEqualTo("密码字符类别数量不足");
        assertThat(result.body().path("data").isNull()).isTrue();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_account WHERE login_account = 'test_auth02007'", Integer.class))
                .isZero();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM auth_credential c JOIN user_account u ON u.id = c.user_id "
                        + "WHERE u.login_account = 'test_auth02007'", Integer.class))
                .isZero();
    }

    @Test
    @Tag("AC-AUTH-02-08")
    void createUserWithTwentyOneCharPasswordRejectedTooLong() {
        String adminToken = loginWithPermissions(ADMIN, PERM_CREATE);
        String tooLongPassword = "Abcd12345678901234567";
        assertThat(tooLongPassword).hasSize(21);
        Map<String, Object> body =
                createUserBody("test_auth02008", "测试八", "1", List.of(), tooLongPassword);

        HttpResult result = createUserAs(adminToken, body, "IDEM-AUTH-02008");

        assertThat(result.status()).isEqualTo(400);
        assertThat(result.body().path("code").asInt()).isEqualTo(110009);
        assertThat(result.body().path("message").asText()).isEqualTo("密码长度超出上限");
        assertThat(result.body().path("data").isNull()).isTrue();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_account WHERE login_account = 'test_auth02008'", Integer.class))
                .isZero();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM auth_credential c JOIN user_account u ON u.id = c.user_id "
                        + "WHERE u.login_account = 'test_auth02008'", Integer.class))
                .isZero();
    }

    @Test
    @Tag("AC-AUTH-02-09")
    void policyMinLengthTenEnforcedForNewUsers() {
        String adminToken = loginWithPermissions(ADMIN, PERMISSION_VIEW, PERMISSION_UPDATE, PERM_CREATE, PERM_LIST);
        HttpResult saved = putSecurityPolicy(
                adminToken, policyBody(10, 20, 3, 90, 30, 8, 5, 5, 15, 0), "IDEM-AUTH-02009-POL");
        assertThat(saved.status()).isEqualTo(200);
        assertThat(saved.body().path("code").asInt()).isZero();
        assertThat(saved.body().path("data").path("passwordMinLength").asInt()).isEqualTo(10);
        assertThat(saved.body().path("data").path("version").asInt()).isEqualTo(1);

        HttpResult rejected = createUserAs(
                adminToken,
                createUserBody("test_auth02009a", "测试九A", "1", List.of(), "Abcd1234"),
                "IDEM-AUTH-02009A");
        assertThat(rejected.status()).isEqualTo(400);
        assertThat(rejected.body().path("code").asInt()).isEqualTo(110008);
        assertThat(rejected.body().path("message").asText()).isEqualTo("密码长度不满足要求");
        assertThat(rejected.body().path("data").isNull()).isTrue();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_account WHERE login_account = 'test_auth02009a'", Integer.class))
                .isZero();

        HttpResult accepted = createUserAs(
                adminToken,
                createUserBody("test_auth02009b", "测试九B", "1", List.of(), "Abcd123456"),
                "IDEM-AUTH-02009B");
        assertThat(accepted.status()).isEqualTo(200);
        assertThat(accepted.body().path("code").asInt()).isZero();
        assertThat(accepted.body().path("data").path("userId").asText()).isNotBlank();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_account WHERE login_account = 'test_auth02009b'", Integer.class))
                .isEqualTo(1);
    }
}
