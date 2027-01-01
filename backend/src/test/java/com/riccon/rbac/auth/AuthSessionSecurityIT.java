package com.riccon.rbac.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import com.riccon.rbac.auth.api.SessionValidator;
import com.riccon.rbac.auth.application.ActiveSessionIndexRebuilder;
import com.riccon.rbac.auth.domain.TokenDigest;
import com.riccon.rbac.platform.AbstractIntegrationTest;
import com.riccon.rbac.platform.domain.AuthContext;

/**
 * 认证链路安全与 Redis 活跃会话索引重建集成测试。
 */
@ExtendWith(OutputCaptureExtension.class)
class AuthSessionSecurityIT extends AbstractIntegrationTest {

    @Autowired
    private SessionValidator sessionValidator;

    @Autowired
    private ActiveSessionIndexRebuilder sessionIndexRebuilder;

    @Test
    @Tag("AC-AUTH-01-05")
    void redisDataLossRebuildsMissingActiveSessionIndexFromAuthSession() {
        String password = newTestPassword();
        seedEnabledUser("rebuilduser", "重建用户", password);
        String captchaId = issueCaptchaData().path("captchaId").asText();
        HttpResult loginResult = login("rebuilduser", password, captchaId, FIXED_CAPTCHA_CODE);
        assertThat(loginResult.status()).isEqualTo(200);
        String token = loginResult.body().path("data").path("token").asText();
        String digest = TokenDigest.sha256Hex(token);
        assertThat(sessionValidator.validate(token)).isPresent();

        flushRedis();
        assertThat(sessionValidator.validate(token)).isEmpty();
        int rebuilt = sessionIndexRebuilder.rebuildMissingActiveSessions();

        assertThat(rebuilt).isEqualTo(1);
        AuthContext context = sessionValidator.validate(token).orElseThrow();
        assertThat(context.loginAccount()).isEqualTo("rebuilduser");
        Long ttlSeconds = redisTemplate.getExpire("rbac:auth:session:" + digest, TimeUnit.SECONDS);
        assertThat(ttlSeconds).isNotNull().isPositive().isLessThanOrEqualTo(1800L);
    }

    @Test
    void redisDataLossSkipsSessionWithinLastActiveThrottleMargin() {
        String password = newTestPassword();
        seedEnabledUser("marginuser", "余量用户", password);
        String captchaId = issueCaptchaData().path("captchaId").asText();
        HttpResult loginResult = login("marginuser", password, captchaId, FIXED_CAPTCHA_CODE);
        assertThat(loginResult.status()).isEqualTo(200);
        String token = loginResult.body().path("data").path("token").asText();

        flushRedis();
        clock.advance(Duration.ofMinutes(29).plusSeconds(30));
        int rebuilt = sessionIndexRebuilder.rebuildMissingActiveSessions();

        assertThat(rebuilt).isZero();
        assertThat(sessionValidator.validate(token)).isEmpty();
    }

    @Test
    @Tag("AC-AUTH-01-05")
    void redisDataLossSkipsIdleExpiredSessionWhenRebuilding() {
        String password = newTestPassword();
        seedEnabledUser("idleuser", "空闲用户", password);
        String captchaId = issueCaptchaData().path("captchaId").asText();
        HttpResult loginResult = login("idleuser", password, captchaId, FIXED_CAPTCHA_CODE);
        assertThat(loginResult.status()).isEqualTo(200);
        String token = loginResult.body().path("data").path("token").asText();

        flushRedis();
        clock.advance(Duration.ofMinutes(31));
        int rebuilt = sessionIndexRebuilder.rebuildMissingActiveSessions();

        assertThat(rebuilt).isZero();
        assertThat(sessionValidator.validate(token)).isEmpty();
        assertThat(redisTemplate.hasKey("rbac:auth:session:" + TokenDigest.sha256Hex(token))).isFalse();
    }

    @Test
    @Tag("AC-AUTH-01-08")
    void sqlInjectionAccountPayloadRejectedWithGenericErrorAndNoServerError() {
        String captchaId = issueCaptchaData().path("captchaId").asText();

        HttpResult result = login("' OR '1'='1", newTestPassword(), captchaId, FIXED_CAPTCHA_CODE);

        assertThat(result.status()).isEqualTo(401);
        assertThat(result.body().path("code").asInt()).isEqualTo(110002);
        assertThat(result.body().path("message").asText()).isEqualTo("账号或密码错误");
        assertThat(result.body().path("data").isNull()).isTrue();
        assertThat(result.rawBody()).doesNotContainIgnoringCase("SQL").doesNotContain("Exception");
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM auth_session", Integer.class)).isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM audit_login_log", Integer.class)).isEqualTo(1);
    }

    @Test
    @Tag("AC-AUTH-01-08")
    void xssAccountPayloadNotReflectedAsHtmlInResponseEnvelope() {
        String captchaId = issueCaptchaData().path("captchaId").asText();

        HttpResult result = login("<script>alert(1)</script>", newTestPassword(), captchaId, FIXED_CAPTCHA_CODE);

        assertThat(result.status()).isEqualTo(401);
        assertThat(result.body().path("code").asInt()).isEqualTo(110002);
        assertThat(result.body().path("message").asText()).isEqualTo("账号或密码错误");
        assertThat(result.rawBody()).doesNotContain("<script>alert(1)</script>");
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM auth_session", Integer.class)).isZero();
    }

    @Test
    @Tag("AC-AUTH-01-05")
    void loginDoesNotLeakPasswordCaptchaCodeOrCredentialHashAndStoresTokenDigest(CapturedOutput output) {
        String validPassword = newTestPassword();
        String wrongPassword = newTestPassword();
        long userId = seedEnabledUser("leakuser", "敏感用户", validPassword);
        String passwordHash = jdbcTemplate.queryForObject(
                "SELECT password_hash FROM auth_credential WHERE user_id = ?", String.class, userId);
        String failureCaptchaId = issueCaptchaData().path("captchaId").asText();

        HttpResult failure = login("leakuser", wrongPassword, failureCaptchaId, FIXED_CAPTCHA_CODE);
        assertThat(failure.status()).isEqualTo(401);
        assertThat(failure.rawBody())
                .doesNotContain(wrongPassword)
                .doesNotContain(validPassword)
                .doesNotContain(passwordHash)
                .doesNotContain(FIXED_CAPTCHA_CODE);
        assertThat(allLoginLogText())
                .doesNotContain(wrongPassword)
                .doesNotContain(validPassword)
                .doesNotContain(passwordHash)
                .doesNotContain(FIXED_CAPTCHA_CODE);

        String successCaptchaId = issueCaptchaData().path("captchaId").asText();
        HttpResult success = login("leakuser", validPassword, successCaptchaId, FIXED_CAPTCHA_CODE);
        assertThat(success.status()).isEqualTo(200);
        assertThat(success.body().path("code").asInt()).isZero();
        String token = success.body().path("data").path("token").asText();
        String tokenDigest = TokenDigest.sha256Hex(token);
        assertThat(success.rawBody())
                .doesNotContain(validPassword)
                .doesNotContain(passwordHash)
                .doesNotContain(FIXED_CAPTCHA_CODE);
        assertThat(allLoginLogText())
                .doesNotContain(validPassword)
                .doesNotContain(passwordHash)
                .doesNotContain(token)
                .doesNotContain(FIXED_CAPTCHA_CODE);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT token_digest FROM auth_session WHERE user_id = ?", String.class, userId))
                .isEqualTo(tokenDigest);
        String redisSessionValue = redisTemplate.opsForValue().get("rbac:auth:session:" + tokenDigest);
        assertThat(redisSessionValue).isNotNull().doesNotContain(token);
        assertThat(redisTemplate.hasKey("rbac:auth:captcha:" + successCaptchaId)).isFalse();
        assertThat(output.getAll())
                .doesNotContain(wrongPassword)
                .doesNotContain(validPassword)
                .doesNotContain(passwordHash)
                .doesNotContain(FIXED_CAPTCHA_CODE)
                .doesNotContain(token)
                .doesNotContain(tokenDigest);
    }

    private String allLoginLogText() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("SELECT * FROM audit_login_log");
        return rows.toString();
    }
}
