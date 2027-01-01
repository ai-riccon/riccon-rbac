package com.riccon.rbac.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.riccon.rbac.user.api.SystemInitCommand;

/**
 * 密码有效期、修改本人密码与强制改密闭环接口集成测试（TC-AUTH-02-010 至 018、021、022，由 AuthPolicyApiIT 继承执行）。
 */
abstract class AbstractPasswordChangePolicyIT extends AbstractPasswordCreationPolicyIT {

    private static final String OLD_PASSWORD = "Oldp1234";
    private static final String NEW_PASSWORD = "Newp5678";

    @Test
    @Tag("AC-AUTH-02-10")
    void expiredPasswordAtNinetyDaysAllowsLoginButBlocksProtectedOperation() {
        long userId = seedUserWithPermissions("zhangsan", "张三", OLD_PASSWORD, PERM_LIST);
        jdbcTemplate.update(
                "UPDATE auth_credential SET password_changed_time = ? WHERE user_id = ?",
                nowLocal().minusDays(91),
                userId);
        HttpResult loginResult = loginWithCaptcha("zhangsan", OLD_PASSWORD);

        assertThat(loginResult.status()).isEqualTo(200);
        assertThat(loginResult.body().path("code").asInt()).isZero();
        assertThat(loginResult.body().path("data").path("token").asText()).isNotBlank();
        assertThat(loginResult.body().path("data").path("passwordExpired").asBoolean()).isTrue();
        assertThat(loginResult.body().path("data").path("passwordChangeRequired").asBoolean()).isFalse();
        String token = loginResult.body().path("data").path("token").asText();

        HttpResult users = getJson("/v1/users", token, null);
        assertThat(users.status()).isEqualTo(403);
        assertThat(users.body().path("code").asInt()).isEqualTo(110006);
        assertThat(users.body().path("message").asText()).isEqualTo("密码已过期，请先修改密码");
        assertThat(users.body().path("data").isNull()).isTrue();

        HttpResult session = getJson("/v1/auth/session", token, null);
        assertThat(session.status()).isEqualTo(200);
        assertThat(session.body().path("data").path("passwordExpired").asBoolean()).isTrue();
        assertThat(session.body().path("data").path("passwordChangeRequired").asBoolean()).isFalse();

        HttpResult logout = postJson("/v1/auth/logout", null, token, null);
        assertThat(logout.status()).isEqualTo(200);
        assertThat(logout.body().path("code").asInt()).isZero();
        assertThat(logout.body().path("data").isNull()).isTrue();
    }

    @Test
    @Tag("AC-AUTH-02-11")
    void expiredUserChangesPasswordRestoresAccessAndResetsExpiry() {
        long userId = seedUserWithPermissions("zhangsan", "张三", OLD_PASSWORD, PERM_LIST);
        jdbcTemplate.update(
                "UPDATE auth_credential SET password_changed_time = ? WHERE user_id = ?",
                nowLocal().minusDays(90),
                userId);
        String token = loginTokenWithCaptcha("zhangsan", OLD_PASSWORD);

        HttpResult changed = changePasswordAs(
                token, OLD_PASSWORD, NEW_PASSWORD, NEW_PASSWORD, "IDEM-PWD-011A");
        assertThat(changed.status()).isEqualTo(200);
        assertThat(changed.body().path("code").asInt()).isZero();
        assertThat(changed.body().path("message").asText()).isEqualTo("success");
        assertThat(changed.body().path("data").isNull()).isTrue();

        HttpResult users = getJson("/v1/users", token, null);
        assertThat(users.status()).isEqualTo(200);
        assertThat(users.body().path("code").asInt()).isZero();
        assertThat(users.body().path("data").path("list").isArray()).isTrue();
        LocalDateTime changedTime = jdbcTemplate.queryForObject(
                "SELECT password_changed_time FROM auth_credential WHERE user_id = ?",
                LocalDateTime.class,
                userId);
        assertThat(changedTime).isEqualTo(nowLocal());

        jdbcTemplate.update(
                "UPDATE auth_credential SET password_changed_time = ? WHERE user_id = ?",
                nowLocal().minusDays(89),
                userId);
        assertThat(getJson("/v1/users", token, null).status()).isEqualTo(200);

        jdbcTemplate.update(
                "UPDATE auth_credential SET password_changed_time = ? WHERE user_id = ?",
                nowLocal().minusDays(90),
                userId);
        HttpResult reexpired = getJson("/v1/users", token, null);
        assertThat(reexpired.status()).isEqualTo(403);
        assertThat(reexpired.body().path("code").asInt()).isEqualTo(110006);
        assertThat(reexpired.body().path("message").asText()).isEqualTo("密码已过期，请先修改密码");
        assertThat(getJson("/v1/auth/session", token, null).status()).isEqualTo(200);
    }

    @Test
    @Tag("AC-AUTH-02-12")
    void passwordAtEightyNineDaysStillAllowsAccess() {
        long userId = seedUserWithPermissions("zhangsan", "张三", OLD_PASSWORD, PERM_LIST);
        jdbcTemplate.update(
                "UPDATE auth_credential SET password_changed_time = ? WHERE user_id = ?",
                nowLocal().minusDays(89),
                userId);
        HttpResult loginResult = loginWithCaptcha("zhangsan", OLD_PASSWORD);
        assertThat(loginResult.status()).isEqualTo(200);
        assertThat(loginResult.body().path("data").path("passwordExpired").asBoolean()).isFalse();
        String token = loginResult.body().path("data").path("token").asText();

        HttpResult users = getJson("/v1/users", token, null);
        assertThat(users.status()).isEqualTo(200);
        assertThat(users.body().path("code").asInt()).isZero();
        assertThat(users.body().path("data").path("list").isArray()).isTrue();
        HttpResult session = getJson("/v1/auth/session", token, null);
        assertThat(session.status()).isEqualTo(200);
        assertThat(session.body().path("data").path("passwordExpired").asBoolean()).isFalse();
    }

    @Test
    @Tag("AC-AUTH-02-13")
    void changeOwnPasswordKeepsCurrentInvalidatesOthersAndAuditsSafely() {
        long userId = seedUserWithPermissions("zhangsan", "张三", OLD_PASSWORD, PERM_LIST);
        String currentToken = loginTokenWithCaptcha("zhangsan", OLD_PASSWORD);
        String otherToken = loginTokenWithCaptcha("zhangsan", OLD_PASSWORD);

        HttpResult changed = changePasswordAs(
                currentToken, OLD_PASSWORD, NEW_PASSWORD, NEW_PASSWORD, "IDEM-PWD-013A");

        assertThat(changed.status()).isEqualTo(200);
        assertThat(changed.body().path("code").asInt()).isZero();
        assertThat(changed.body().path("data").isNull()).isTrue();
        assertThat(header(changed, "Idempotent-Replay")).isNull();
        assertThat(getJson("/v1/auth/session", currentToken, null).status()).isEqualTo(200);
        HttpResult otherSession = getJson("/v1/auth/session", otherToken, null);
        assertThat(otherSession.status()).isEqualTo(401);
        assertThat(otherSession.body().path("code").asInt()).isEqualTo(100002);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_operation_log WHERE module_type = 1 "
                        + "AND operation_type = 11 AND result_status = 1", Integer.class))
                .isEqualTo(1);
        Map<String, Object> audit = jdbcTemplate.queryForMap(
                "SELECT * FROM audit_operation_log WHERE module_type = 1 AND operation_type = 11 "
                        + "AND result_status = 1 ORDER BY id DESC LIMIT 1");
        String hash = jdbcTemplate.queryForObject(
                "SELECT password_hash FROM auth_credential WHERE user_id = ?", String.class, userId);
        String auditText = String.join("|", audit.values().stream().map(String::valueOf).toList());
        assertThat(auditText)
                .doesNotContain(OLD_PASSWORD)
                .doesNotContain(NEW_PASSWORD)
                .doesNotContain(hash)
                .doesNotContainIgnoringCase("password");
    }

    @Test
    @Tag("AC-AUTH-02-14")
    void changePasswordRejectedForWrongOldMismatchOrWeakNew() {
        seedUserWithPermissions("zhangsan", "张三", OLD_PASSWORD, PERM_LIST);
        String token = loginTokenWithCaptcha("zhangsan", OLD_PASSWORD);

        HttpResult wrongOld = changePasswordAs(
                token, "Wrong1234", NEW_PASSWORD, NEW_PASSWORD, "IDEM-PWD-014A");
        assertThat(wrongOld.status()).isEqualTo(400);
        assertThat(wrongOld.body().path("code").asInt()).isEqualTo(110011);
        assertThat(wrongOld.body().path("message").asText()).isEqualTo("原密码不正确");
        assertThat(wrongOld.body().path("data").isNull()).isTrue();

        HttpResult mismatch = changePasswordAs(
                token, OLD_PASSWORD, NEW_PASSWORD, "Other5678", "IDEM-PWD-014B");
        assertThat(mismatch.status()).isEqualTo(400);
        assertThat(mismatch.body().path("code").asInt()).isEqualTo(110012);
        assertThat(mismatch.body().path("message").asText()).isEqualTo("两次输入的新密码不一致");
        assertThat(mismatch.body().path("data").isNull()).isTrue();

        HttpResult weak = changePasswordAs(
                token, OLD_PASSWORD, "abcdefgh", "abcdefgh", "IDEM-PWD-014C");
        assertThat(weak.status()).isEqualTo(400);
        assertThat(weak.body().path("code").asInt()).isEqualTo(110010);
        assertThat(weak.body().path("message").asText()).isEqualTo("密码字符类别数量不足");
        assertThat(weak.body().path("data").isNull()).isTrue();

        HttpResult oldLogin = loginWithCaptcha("zhangsan", OLD_PASSWORD);
        assertThat(oldLogin.status()).isEqualTo(200);
        assertThat(oldLogin.body().path("code").asInt()).isZero();
        assertThat(oldLogin.body().path("data").path("token").asText()).isNotBlank();
    }

    @Test
    @Tag("AC-AUTH-02-15")
    void initialAdminFirstLoginMustChangePasswordThenGainsAccess() {
        String initialPassword = "Initp1234";
        systemInitializationApi.initialize(
                new SystemInitCommand("根部门", "init_admin", "初始管理员", initialPassword));
        seedMenu(0L, "用户管理查询", 2, PERM_LIST, 1);
        HttpResult loginResult = loginWithCaptcha("init_admin", initialPassword);

        assertThat(loginResult.status()).isEqualTo(200);
        assertThat(loginResult.body().path("data").path("passwordChangeRequired").asBoolean()).isTrue();
        assertThat(loginResult.body().path("data").path("token").asText()).isNotBlank();
        String token = loginResult.body().path("data").path("token").asText();
        HttpResult blocked = getJson("/v1/users", token, null);
        assertThat(blocked.status()).isEqualTo(403);
        assertThat(blocked.body().path("code").asInt()).isEqualTo(110007);
        assertThat(blocked.body().path("message").asText()).isEqualTo("须先修改密码");
        assertThat(blocked.body().path("data").isNull()).isTrue();

        HttpResult changed = changePasswordAs(
                token, initialPassword, NEW_PASSWORD, NEW_PASSWORD, "IDEM-PWD-015A");
        assertThat(changed.status()).isEqualTo(200);
        assertThat(changed.body().path("code").asInt()).isZero();
        assertThat(changed.body().path("data").isNull()).isTrue();
        HttpResult users = getJson("/v1/users", token, null);
        assertThat(users.status()).isEqualTo(200);
        assertThat(users.body().path("code").asInt()).isZero();
        assertThat(users.body().path("data").path("list").isArray()).isTrue();
    }

    @Test
    @Tag("AC-AUTH-02-16")
    void newUserFirstLoginMustChangePasswordThenCanManageUsers() {
        String adminToken = loginWithPermissions("admin", PERM_CREATE, PERM_LIST);
        long roleId = seedAssignableRole("ROLE_AUTH02016", PERM_LIST);
        HttpResult created = createUserAs(
                adminToken,
                createUserBody("newuser", "新用户", "1", List.of(String.valueOf(roleId)), "Abcd1234"),
                "IDEM-AUTH-02016-CREATE");
        assertThat(created.status()).as("创建用户 body=%s", created.rawBody()).isEqualTo(200);

        HttpResult loginResult = loginWithCaptcha("newuser", "Abcd1234");
        assertThat(loginResult.status()).isEqualTo(200);
        assertThat(loginResult.body().path("data").path("passwordChangeRequired").asBoolean()).isTrue();
        String token = loginResult.body().path("data").path("token").asText();
        HttpResult blocked = getJson("/v1/users", token, null);
        assertThat(blocked.status()).isEqualTo(403);
        assertThat(blocked.body().path("code").asInt()).isEqualTo(110007);
        assertThat(blocked.body().path("message").asText()).isEqualTo("须先修改密码");

        HttpResult changed = changePasswordAs(
                token, "Abcd1234", NEW_PASSWORD, NEW_PASSWORD, "IDEM-PWD-016A");
        assertThat(changed.status()).isEqualTo(200);
        assertThat(changed.body().path("code").asInt()).isZero();
        HttpResult users = getJson("/v1/users", token, null);
        assertThat(users.status()).isEqualTo(200);
        assertThat(users.body().path("data").path("list").isArray()).isTrue();
    }

    @Test
    @Tag("AC-AUTH-02-17")
    void resetUserFirstLoginMustChangePasswordThenRecoversAccess() {
        String adminToken = loginWithPermissions("admin", PERM_RESET, PERM_LIST);
        long userId = seedUserWithPermissions("targetuser", "目标用户", OLD_PASSWORD, PERM_LIST);
        HttpResult reset = resetUserPasswordAs(adminToken, userId, "Temp1234", 0, "IDEM-AUTH-02017-RESET");
        assertThat(reset.status()).as("重置密码 body=%s", reset.rawBody()).isEqualTo(200);
        assertThat(reset.body().path("data").path("version").asInt()).isEqualTo(1);

        HttpResult loginResult = loginWithCaptcha("targetuser", "Temp1234");
        assertThat(loginResult.status()).isEqualTo(200);
        assertThat(loginResult.body().path("data").path("passwordChangeRequired").asBoolean()).isTrue();
        String token = loginResult.body().path("data").path("token").asText();
        HttpResult blocked = getJson("/v1/users", token, null);
        assertThat(blocked.status()).isEqualTo(403);
        assertThat(blocked.body().path("code").asInt()).isEqualTo(110007);
        assertThat(blocked.body().path("message").asText()).isEqualTo("须先修改密码");

        HttpResult changed = changePasswordAs(
                token, "Temp1234", NEW_PASSWORD, NEW_PASSWORD, "IDEM-PWD-017A");
        assertThat(changed.status()).isEqualTo(200);
        assertThat(changed.body().path("code").asInt()).isZero();
        HttpResult users = getJson("/v1/users", token, null);
        assertThat(users.status()).isEqualTo(200);
        assertThat(users.body().path("data").path("list").isArray()).isTrue();
    }

    @Test
    @Tag("AC-AUTH-02-18")
    void forcedChangeUserCannotAccessUserManagementBeforeChange() {
        String adminToken = loginWithPermissions("admin", PERM_CREATE, PERM_LIST);
        long roleId = seedAssignableRole("ROLE_AUTH02018", PERM_LIST);
        HttpResult created = createUserAs(
                adminToken,
                createUserBody("newuser", "新用户", "1", List.of(String.valueOf(roleId)), "Abcd1234"),
                "IDEM-AUTH-02018-CREATE");
        assertThat(created.status()).as("创建用户 body=%s", created.rawBody()).isEqualTo(200);

        HttpResult loginResult = loginWithCaptcha("newuser", "Abcd1234");
        assertThat(loginResult.status()).isEqualTo(200);
        assertThat(loginResult.body().path("data").path("passwordChangeRequired").asBoolean()).isTrue();
        String token = loginResult.body().path("data").path("token").asText();
        HttpResult users = getJson("/v1/users?pageNum=1&pageSize=20", token, null);
        assertThat(users.status()).isEqualTo(403);
        assertThat(users.body().path("code").asInt()).isEqualTo(110007);
        assertThat(users.body().path("message").asText()).isEqualTo("须先修改密码");
        assertThat(users.body().path("data").isNull()).isTrue();
        HttpResult session = getJson("/v1/auth/session", token, null);
        assertThat(session.status()).isEqualTo(200);
        assertThat(session.body().path("data").path("passwordChangeRequired").asBoolean()).isTrue();
    }

    @Test
    @Tag("AC-AUTH-02-13")
    void changePasswordSameKeyReplayDoesNotChangeAgain() {
        seedUserWithPermissions("zhangsan", "张三", OLD_PASSWORD, PERM_LIST);
        String token = loginTokenWithCaptcha("zhangsan", OLD_PASSWORD);
        String key = "IDEM-PWD-021";

        HttpResult first = changePasswordAs(token, OLD_PASSWORD, NEW_PASSWORD, NEW_PASSWORD, key);
        HttpResult replay = changePasswordAs(token, OLD_PASSWORD, NEW_PASSWORD, NEW_PASSWORD, key);

        assertThat(first.status()).isEqualTo(200);
        assertThat(first.body().path("code").asInt()).isZero();
        assertThat(first.body().path("data").isNull()).isTrue();
        assertThat(header(first, "Idempotent-Replay")).isNull();
        assertThat(replay.status()).isEqualTo(200);
        assertThat(replay.body().path("code").asInt()).isZero();
        assertThat(replay.body().path("data").isNull()).isTrue();
        assertThat(header(replay, "Idempotent-Replay")).isEqualTo("true");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_operation_log WHERE module_type = 1 "
                        + "AND operation_type = 11 AND result_status = 1", Integer.class))
                .isEqualTo(1);
        HttpResult newLogin = loginWithCaptcha("zhangsan", NEW_PASSWORD);
        assertThat(newLogin.status()).isEqualTo(200);
        assertThat(newLogin.body().path("code").asInt()).isZero();
        String newToken = newLogin.body().path("data").path("token").asText();
        assertThat(newToken).isNotBlank();
        HttpResult newSession = getJson("/v1/auth/session", newToken, null);
        assertThat(newSession.status()).isEqualTo(200);
        assertThat(newSession.body().path("code").asInt()).isZero();
    }

    @Test
    @Tag("AC-AUTH-02-13")
    void changePasswordCrossUserSameKeyConflict() {
        seedUserWithPermissions("zhangsan", "张三", OLD_PASSWORD, PERM_LIST);
        seedUserWithPermissions("lisi", "李四", "Lisi1234", PERM_LIST);
        String zhangsanToken = loginTokenWithCaptcha("zhangsan", OLD_PASSWORD);
        String lisiToken = loginTokenWithCaptcha("lisi", "Lisi1234");
        String key = "IDEM-PWD-022";

        HttpResult first = changePasswordAs(
                zhangsanToken, OLD_PASSWORD, NEW_PASSWORD, NEW_PASSWORD, key);
        HttpResult conflict = changePasswordAs(
                lisiToken, "Lisi1234", NEW_PASSWORD, NEW_PASSWORD, key);

        assertThat(first.status()).isEqualTo(200);
        assertThat(conflict.status()).isEqualTo(409);
        assertThat(conflict.body().path("code").asInt()).isEqualTo(100006);
        assertThat(conflict.body().path("message").asText()).isEqualTo("幂等键对应的请求参数不一致");
        assertThat(conflict.body().path("data").isNull()).isTrue();
        assertThat(header(conflict, "Idempotent-Replay")).isNull();
        HttpResult lisiLogin = loginWithCaptcha("lisi", "Lisi1234");
        assertThat(lisiLogin.status()).isEqualTo(200);
        assertThat(lisiLogin.body().path("code").asInt()).isZero();
    }

    @Test
    void changePasswordRequiresAuthentication() {
        HttpResult result = postJsonWithHeaders(
                PASSWORD_CHANGE_PATH,
                changePasswordBody(OLD_PASSWORD, NEW_PASSWORD, NEW_PASSWORD),
                null,
                idempotencyHeaders("IDEM-PWD-AUTH-01"));

        assertThat(result.status()).isEqualTo(401);
        assertThat(result.body().path("code").asInt()).isEqualTo(100002);
        assertThat(result.body().path("message").asText()).isEqualTo("未认证或凭证已过期");
        assertThat(result.body().path("data").isNull()).isTrue();
    }

    @Test
    void changePasswordRequiresIdempotencyKeyAndValidBody() {
        seedUserWithPermissions("zhangsan", "张三", OLD_PASSWORD, PERM_LIST);
        String token = loginTokenWithCaptcha("zhangsan", OLD_PASSWORD);

        HttpResult missingKey = postJsonWithHeaders(
                PASSWORD_CHANGE_PATH,
                changePasswordBody(OLD_PASSWORD, NEW_PASSWORD, NEW_PASSWORD),
                token,
                Map.of());
        assertThat(missingKey.status()).isEqualTo(400);
        assertThat(missingKey.body().path("code").asInt()).isEqualTo(100001);
        assertThat(missingKey.body().path("message").asText()).isEqualTo("请求参数不合法");

        HttpResult missingField = postJsonWithHeaders(
                PASSWORD_CHANGE_PATH,
                Map.of("oldPassword", OLD_PASSWORD, "newPassword", NEW_PASSWORD),
                token,
                idempotencyHeaders("IDEM-PWD-VALID-01"));
        assertThat(missingField.status()).isEqualTo(400);
        assertThat(missingField.body().path("code").asInt()).isEqualTo(100001);
        assertThat(missingField.body().path("message").asText()).isEqualTo("请求参数不合法");
    }
}
