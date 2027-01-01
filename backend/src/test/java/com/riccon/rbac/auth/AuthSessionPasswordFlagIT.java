package com.riccon.rbac.auth;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.JsonNode;

/**
 * 密码强制改密/密码过期标记的认证过滤集成测试：验证 110006/110007 拒绝业务受保护接口，
 * 同时 /v1/auth/session 与 /v1/auth/logout 豁免可正常访问。
 */
class AuthSessionPasswordFlagIT extends AbstractAuthSessionIntegrationTest {

    @Test
    void passwordChangeRequiredRejectsProtectedOperationsButAllowsSessionContextAndLogout() {
        String password = newTestPassword();
        long userId = seedEnabledUser("zhangsan", "张三", password);
        grantPermissions(userId, "ROLE_FORCE_CHANGE", "sys:test:query");
        jdbcTemplate.update(
                "UPDATE auth_credential SET is_password_change_required = 1 WHERE user_id = ?", userId);
        HttpResult loginResult = loginWithCaptcha("zhangsan", password);

        assertThat(loginResult.status()).isEqualTo(200);
        assertThat(loginResult.body().path("data").path("passwordChangeRequired").asBoolean()).isTrue();
        String token = loginResult.body().path("data").path("token").asText();
        HttpResult probe = getJson("/v1/platform-probe/query", token, null);
        HttpResult online = getJson("/v1/auth/online-sessions", token, null);

        assertThat(probe.status()).isEqualTo(403);
        assertThat(probe.body().path("code").asInt()).isEqualTo(110007);
        assertThat(probe.body().path("message").asText()).isEqualTo("须先修改密码");
        assertThat(probe.body().path("data").isNull()).isTrue();
        assertThat(online.status()).isEqualTo(403);
        assertThat(online.body().path("code").asInt()).isEqualTo(110007);
        assertThat(sessionStatus(userId)).isEqualTo(1);

        HttpResult sessionContext = getJson("/v1/auth/session", token, null);
        assertThat(sessionContext.status()).isEqualTo(200);
        assertThat(sessionContext.body().path("data").path("passwordChangeRequired").asBoolean()).isTrue();
        assertThat(sessionContext.body().path("data").path("passwordExpired").asBoolean()).isFalse();

        HttpResult logout = postJson("/v1/auth/logout", null, token, null);
        assertThat(logout.status()).isEqualTo(200);
        assertThat(logout.body().path("code").asInt()).isZero();
        assertThat(sessionStatus(userId)).isEqualTo(3);
        assertThat(getJson("/v1/auth/session", token, null).status()).isEqualTo(401);
    }

    @Test
    void passwordExpiredRejectsProtectedOperationsButAllowsSessionContextAndLogout() {
        String password = newTestPassword();
        long userId = seedEnabledUser("lisi", "李四", password);
        grantPermissions(userId, "ROLE_EXPIRED_PASSWORD", "sys:test:query");
        jdbcTemplate.update(
                "UPDATE auth_credential SET password_changed_time = ? WHERE user_id = ?",
                nowLocal().minusDays(91),
                userId);
        HttpResult loginResult = loginWithCaptcha("lisi", password);

        assertThat(loginResult.status()).isEqualTo(200);
        assertThat(loginResult.body().path("data").path("passwordExpired").asBoolean()).isTrue();
        String token = loginResult.body().path("data").path("token").asText();
        HttpResult probe = getJson("/v1/platform-probe/query", token, null);

        assertThat(probe.status()).isEqualTo(403);
        assertThat(probe.body().path("code").asInt()).isEqualTo(110006);
        assertThat(probe.body().path("message").asText()).isEqualTo("密码已过期，请先修改密码");
        assertThat(probe.body().path("data").isNull()).isTrue();
        assertThat(sessionStatus(userId)).isEqualTo(1);

        HttpResult sessionContext = getJson("/v1/auth/session", token, null);
        assertThat(sessionContext.status()).isEqualTo(200);
        assertThat(sessionContext.body().path("data").path("passwordExpired").asBoolean()).isTrue();
        assertThat(sessionContext.body().path("data").path("passwordChangeRequired").asBoolean()).isFalse();

        HttpResult logout = postJson("/v1/auth/logout", null, token, null);
        assertThat(logout.status()).isEqualTo(200);
        assertThat(sessionStatus(userId)).isEqualTo(3);
    }

    private HttpResult loginWithCaptcha(String account, String password) {
        JsonNode captcha = issueCaptchaData();
        return login(account, password, captcha.path("captchaId").asText(), FIXED_CAPTCHA_CODE);
    }

    private int sessionStatus(long userId) {
        return jdbcTemplate.queryForObject(
                "SELECT session_status FROM auth_session WHERE user_id = ? ORDER BY id DESC LIMIT 1",
                Integer.class,
                userId);
    }
}
