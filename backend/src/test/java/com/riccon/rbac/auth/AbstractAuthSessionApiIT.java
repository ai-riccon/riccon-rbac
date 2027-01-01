package com.riccon.rbac.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import tools.jackson.databind.JsonNode;

/**
 * 认证登录链路接口集成测试公共用例，覆盖 AC-AUTH-01-01 至 AC-AUTH-01-11、19、20 与 Redis 失败关闭，
 * 由 AuthSessionApiIT 继承并在同一测试标识下执行。
 */
abstract class AbstractAuthSessionApiIT extends AbstractAuthSessionIntegrationTest {

    private static final String VALID_ACCOUNT = "zhangsan";
    private static final String VALID_REAL_NAME = "张三";
    private static final String DISABLED_ACCOUNT = "lisi";
    private static final String MISSING_ACCOUNT = "test_missing";

    @Test
    @Tag("AC-AUTH-01-01")
    void captchaWithinTtlLoginSucceedsAndReuseDenied() {
        String validPassword = newTestPassword();
        long userId = seedEnabledUser(VALID_ACCOUNT, VALID_REAL_NAME, validPassword);
        JsonNode captcha = issueCaptchaData();
        String captchaId = captcha.path("captchaId").asText();
        assertThat(captcha.path("imageBase64").asText()).isNotBlank();
        assertThat(captcha.path("expireSeconds").asInt()).isEqualTo(300);

        clock.advance(Duration.ofMinutes(4));
        HttpResult first = login(VALID_ACCOUNT, validPassword, captchaId, FIXED_CAPTCHA_CODE);

        assertThat(first.status()).isEqualTo(200);
        assertThat(first.body().path("code").asInt()).isZero();
        assertThat(first.body().path("data").path("token").asText()).isNotBlank();
        assertThat(OffsetDateTime.parse(first.body().path("data").path("expiresAt").asText()).toInstant())
                .isEqualTo(clock.instant().plus(Duration.ofHours(8)));
        assertThat(first.body().path("data").path("passwordChangeRequired").asBoolean()).isFalse();
        assertThat(first.body().path("data").path("passwordExpired").asBoolean()).isFalse();
        assertThat(first.body().path("data").path("user").path("loginAccount").asText()).isEqualTo("z***n");
        assertThat(first.body().path("data").path("user").path("realName").asText()).isEqualTo("张*");
        assertThat(first.body().path("data").path("user").path("userId").asText()).isEqualTo(String.valueOf(userId));
        assertThat(sessionCount(userId, 1)).isEqualTo(1);
        assertThat(loginSuccessLogCount(VALID_ACCOUNT)).isEqualTo(1);

        HttpResult reuse = login(VALID_ACCOUNT, validPassword, captchaId, FIXED_CAPTCHA_CODE);

        assertThat(reuse.status()).isEqualTo(400);
        assertThat(reuse.body().path("code").asInt()).isEqualTo(110001);
        assertThat(reuse.body().path("message").asText()).isEqualTo("验证码无效或已过期");
        assertThat(reuse.body().path("data").isNull()).isTrue();
        assertThat(sessionCount(userId, 1)).isEqualTo(1);
        assertThat(lastFailureReason()).isEqualTo("验证码无效或已过期");
    }

    @Test
    @Tag("AC-AUTH-01-02")
    void captchaExpiredAfterSixMinutesRejected() {
        String validPassword = newTestPassword();
        long userId = seedEnabledUser(VALID_ACCOUNT, VALID_REAL_NAME, validPassword);
        String captchaId = issueCaptchaData().path("captchaId").asText();

        clock.advance(Duration.ofMinutes(6));
        HttpResult result = login(VALID_ACCOUNT, validPassword, captchaId, FIXED_CAPTCHA_CODE);

        assertThat(result.status()).isEqualTo(400);
        assertThat(result.body().path("code").asInt()).isEqualTo(110001);
        assertThat(result.body().path("message").asText()).isEqualTo("验证码无效或已过期");
        assertThat(result.body().path("data").isNull()).isTrue();
        assertThat(sessionCount(userId, null)).isZero();
        assertThat(loginSuccessLogCount(VALID_ACCOUNT)).isZero();
        assertThat(lastFailureReason()).isEqualTo("验证码无效或已过期");
        assertThat(loginFailureLogCount()).isEqualTo(1);
    }

    @Test
    @Tag("AC-AUTH-01-03")
    void usedCaptchaReuseRejected() {
        String validPassword = newTestPassword();
        long userId = seedEnabledUser(VALID_ACCOUNT, VALID_REAL_NAME, validPassword);
        String captchaId = issueCaptchaData().path("captchaId").asText();

        HttpResult first = login(VALID_ACCOUNT, validPassword, captchaId, FIXED_CAPTCHA_CODE);
        HttpResult second = login(VALID_ACCOUNT, validPassword, captchaId, FIXED_CAPTCHA_CODE);

        assertThat(first.status()).isEqualTo(200);
        assertThat(first.body().path("code").asInt()).isZero();
        assertThat(second.status()).isEqualTo(400);
        assertThat(second.body().path("code").asInt()).isEqualTo(110001);
        assertThat(second.body().path("message").asText()).isEqualTo("验证码无效或已过期");
        assertThat(second.body().path("data").isNull()).isTrue();
        assertThat(sessionCount(userId, 1)).isEqualTo(1);
        assertThat(loginFailureLogCount()).isEqualTo(1);
    }

    @Test
    @Tag("AC-AUTH-01-04")
    void mismatchedOrMissingCaptchaRejectedWithoutFailCount() {
        String validPassword = newTestPassword();
        long userId = seedEnabledUser(VALID_ACCOUNT, VALID_REAL_NAME, validPassword);
        String captchaId = issueCaptchaData().path("captchaId").asText();

        HttpResult mismatched = login(VALID_ACCOUNT, validPassword, captchaId, WRONG_CAPTCHA_CODE);
        String secondCaptchaId = issueCaptchaData().path("captchaId").asText();
        HttpResult missing = login(VALID_ACCOUNT, validPassword, null, null);
        assertThat(secondCaptchaId).isNotBlank();

        assertThat(mismatched.status()).isEqualTo(400);
        assertThat(mismatched.body().path("code").asInt()).isEqualTo(110001);
        assertThat(mismatched.body().path("message").asText()).isEqualTo("验证码无效或已过期");
        assertThat(mismatched.body().path("data").isNull()).isTrue();
        assertThat(missing.status()).isEqualTo(400);
        assertThat(missing.body().path("code").asInt()).isEqualTo(110001);
        assertThat(missing.body().path("message").asText()).isEqualTo("验证码无效或已过期");
        assertThat(missing.body().path("data").isNull()).isTrue();
        assertThat(sessionCount(userId, null)).isZero();
        assertThat(loginSuccessLogCount(VALID_ACCOUNT)).isZero();
        assertThat(loginFailureLogCount()).isEqualTo(2);
        assertThat(failedAttemptCount(userId)).isZero();
        assertThat(loginLogColumnCount("login_account", VALID_ACCOUNT)).isEqualTo(2);
    }

    @Test
    @Tag("AC-AUTH-01-05")
    void validCredentialsLoginSuccessWritesLoginLog() {
        String validPassword = newTestPassword();
        long userId = seedEnabledUser(VALID_ACCOUNT, VALID_REAL_NAME, validPassword);
        String captchaId = issueCaptchaData().path("captchaId").asText();

        HttpResult result = login(VALID_ACCOUNT, validPassword, captchaId, FIXED_CAPTCHA_CODE);

        assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().path("code").asInt()).isZero();
        assertThat(result.body().path("data").path("token").asText()).isNotBlank();
        assertThat(result.body().path("data").path("user").path("loginAccount").asText()).isEqualTo("z***n");
        assertThat(result.body().path("data").path("user").path("realName").asText()).isEqualTo("张*");
        assertThat(sessionCount(userId, 1)).isEqualTo(1);
        Map<String, Object> log = jdbcTemplate.queryForMap(
                "SELECT login_account, event_type, result_status, failure_reason, source_ip, operate_time "
                        + "FROM audit_login_log WHERE login_account = ? ORDER BY id DESC LIMIT 1",
                VALID_ACCOUNT);
        assertThat(((Number) log.get("event_type")).intValue()).isEqualTo(1);
        assertThat(((Number) log.get("result_status")).intValue()).isEqualTo(1);
        assertThat(String.valueOf(log.get("failure_reason"))).isEmpty();
        assertThat(String.valueOf(log.get("source_ip"))).isNotBlank();
        assertThat(log.get("operate_time")).isNotNull();
    }

    @Test
    @Tag("AC-AUTH-01-06")
    void wrongPasswordLoginFailsIncrementsFailCount() {
        String validPassword = newTestPassword();
        String wrongPassword = newTestPassword();
        long userId = seedEnabledUser(VALID_ACCOUNT, VALID_REAL_NAME, validPassword);
        String captchaId = issueCaptchaData().path("captchaId").asText();

        HttpResult result = login(VALID_ACCOUNT, wrongPassword, captchaId, FIXED_CAPTCHA_CODE);

        assertThat(result.status()).isEqualTo(401);
        assertThat(result.body().path("code").asInt()).isEqualTo(110002);
        assertThat(result.body().path("message").asText()).isEqualTo("账号或密码错误");
        assertThat(result.body().path("data").isNull()).isTrue();
        assertThat(sessionCount(userId, null)).isZero();
        assertThat(lastFailureReason()).isEqualTo("密码错误");
        assertThat(failedAttemptCount(userId)).isEqualTo(1);
    }

    @Test
    @Tag("AC-AUTH-01-07")
    void disabledUserLoginRejected() {
        String validPassword = newTestPassword();
        long userId = seedUser(DISABLED_ACCOUNT, "李四", 2, validPassword);
        String captchaId = issueCaptchaData().path("captchaId").asText();

        HttpResult result = login(DISABLED_ACCOUNT, validPassword, captchaId, FIXED_CAPTCHA_CODE);

        assertThat(result.status()).isEqualTo(401);
        assertThat(result.body().path("code").asInt()).isEqualTo(110003);
        assertThat(result.body().path("message").asText()).isEqualTo("账号已停用");
        assertThat(result.body().path("data").isNull()).isTrue();
        assertThat(sessionCount(userId, null)).isZero();
        assertThat(lastFailureReason()).isEqualTo("账号已停用");
        assertThat(failedAttemptCount(userId)).isZero();
    }

    @Test
    @Tag("AC-AUTH-01-08")
    void missingAccountLoginRejectedWithGenericCredentialError() {
        String captchaId = issueCaptchaData().path("captchaId").asText();

        HttpResult result = login(MISSING_ACCOUNT, newTestPassword(), captchaId, FIXED_CAPTCHA_CODE);

        assertThat(result.status()).isEqualTo(401);
        assertThat(result.body().path("code").asInt()).isEqualTo(110002);
        assertThat(result.body().path("message").asText()).isEqualTo("账号或密码错误");
        assertThat(result.body().path("message").asText()).doesNotContain("不存在");
        assertThat(result.body().path("data").isNull()).isTrue();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM auth_session", Integer.class)).isZero();
        assertThat(lastFailureReason()).isNotBlank();
    }

    @Test
    @Tag("AC-AUTH-01-09")
    void lockedAfterFiveFailuresRejectsSixthCorrectPassword() {
        String validPassword = newTestPassword();
        String wrongPassword = newTestPassword();
        long userId = seedEnabledUser(VALID_ACCOUNT, VALID_REAL_NAME, validPassword);

        for (int attempt = 1; attempt <= 5; attempt++) {
            String captchaId = issueCaptchaData().path("captchaId").asText();
            HttpResult failure = login(VALID_ACCOUNT, wrongPassword, captchaId, FIXED_CAPTCHA_CODE);
            assertThat(failure.status()).isEqualTo(401);
            assertThat(failure.body().path("code").asInt()).isEqualTo(110002);
            assertThat(failedAttemptCount(userId)).isEqualTo(attempt);
        }
        LocalDateTime expectedLockUntil = nowLocal().plusMinutes(15);
        LocalDateTime lockUntil = lockUntil(userId);
        assertThat(lockUntil).isEqualTo(expectedLockUntil);

        String sixthCaptchaId = issueCaptchaData().path("captchaId").asText();
        HttpResult sixth = login(VALID_ACCOUNT, validPassword, sixthCaptchaId, FIXED_CAPTCHA_CODE);

        assertThat(sixth.status()).isEqualTo(401);
        assertThat(sixth.body().path("code").asInt()).isEqualTo(110004);
        assertThat(sixth.body().path("message").asText()).matches("账号已锁定，剩余 \\d+ 分钟");
        assertThat(sixth.body().path("message").asText()).contains("15");
        assertThat(sixth.body().path("data").isNull()).isTrue();
        assertThat(sessionCount(userId, null)).isZero();
        assertThat(lockUntil(userId)).isEqualTo(expectedLockUntil);
        assertThat(lastFailureReason()).isEqualTo("账号已锁定");
    }

    @Test
    @Tag("AC-AUTH-01-10")
    void lockedRetryDoesNotExtendThenUnlocksAfterFifteenMinutes() {
        String validPassword = newTestPassword();
        String wrongPassword = newTestPassword();
        long userId = seedEnabledUser(VALID_ACCOUNT, VALID_REAL_NAME, validPassword);
        lockAccountByFiveFailures(VALID_ACCOUNT, wrongPassword);
        LocalDateTime originalLockUntil = lockUntil(userId);

        clock.advance(Duration.ofMinutes(5));
        String captchaId = issueCaptchaData().path("captchaId").asText();
        HttpResult locked = login(VALID_ACCOUNT, validPassword, captchaId, FIXED_CAPTCHA_CODE);

        assertThat(locked.status()).isEqualTo(401);
        assertThat(locked.body().path("code").asInt()).isEqualTo(110004);
        assertThat(locked.body().path("message").asText()).isEqualTo("账号已锁定，剩余 10 分钟");
        assertThat(locked.body().path("data").isNull()).isTrue();
        assertThat(lockUntil(userId)).isEqualTo(originalLockUntil);
        assertThat(sessionCount(userId, null)).isZero();

        clock.advance(Duration.ofMinutes(10));
        String secondCaptchaId = issueCaptchaData().path("captchaId").asText();
        HttpResult unlocked = login(VALID_ACCOUNT, validPassword, secondCaptchaId, FIXED_CAPTCHA_CODE);

        assertThat(unlocked.status()).isEqualTo(200);
        assertThat(unlocked.body().path("code").asInt()).isZero();
        assertThat(unlocked.body().path("data").path("token").asText()).isNotBlank();
        assertThat(failedAttemptCount(userId)).isZero();
        assertThat(sessionCount(userId, 1)).isEqualTo(1);
    }

    @Test
    @Tag("AC-AUTH-01-11")
    void fourFailuresThenCorrectLoginSucceedsAndResetsCount() {
        String validPassword = newTestPassword();
        String wrongPassword = newTestPassword();
        long userId = seedEnabledUser(VALID_ACCOUNT, VALID_REAL_NAME, validPassword);

        for (int attempt = 1; attempt <= 4; attempt++) {
            String captchaId = issueCaptchaData().path("captchaId").asText();
            HttpResult failure = login(VALID_ACCOUNT, wrongPassword, captchaId, FIXED_CAPTCHA_CODE);
            assertThat(failure.status()).isEqualTo(401);
            assertThat(failure.body().path("code").asInt()).isEqualTo(110002);
            assertThat(failedAttemptCount(userId)).isEqualTo(attempt);
        }
        String fifthCaptchaId = issueCaptchaData().path("captchaId").asText();
        HttpResult fifth = login(VALID_ACCOUNT, validPassword, fifthCaptchaId, FIXED_CAPTCHA_CODE);
        assertThat(fifth.status()).isEqualTo(200);
        assertThat(fifth.body().path("code").asInt()).isZero();
        assertThat(fifth.body().path("data").path("token").asText()).isNotBlank();
        assertThat(failedAttemptCount(userId)).isZero();

        String sixthCaptchaId = issueCaptchaData().path("captchaId").asText();
        HttpResult next = login(VALID_ACCOUNT, wrongPassword, sixthCaptchaId, FIXED_CAPTCHA_CODE);

        assertThat(next.status()).isEqualTo(401);
        assertThat(next.body().path("code").asInt()).isEqualTo(110002);
        assertThat(failedAttemptCount(userId)).isEqualTo(1);
        assertThat(lockUntil(userId)).isNull();
    }

    @Test
    @Tag("AC-AUTH-01-19")
    void accountRateLimitEleventhRejectedAndWindowRecovers() {
        String validPassword = newTestPassword();
        long userId = seedEnabledUser(VALID_ACCOUNT, VALID_REAL_NAME, validPassword);
        for (int attempt = 1; attempt <= 10; attempt++) {
            String captchaId = issueCaptchaData().path("captchaId").asText();
            HttpResult result = login(VALID_ACCOUNT, validPassword, captchaId, WRONG_CAPTCHA_CODE);
            assertThat(result.status()).isEqualTo(400);
            assertThat(result.body().path("code").asInt()).isEqualTo(110001);
        }

        String eleventhCaptchaId = issueCaptchaData().path("captchaId").asText();
        HttpResult eleventh = login(VALID_ACCOUNT, validPassword, eleventhCaptchaId, FIXED_CAPTCHA_CODE);

        assertThat(eleventh.status()).isEqualTo(429);
        assertThat(eleventh.body().path("code").asInt()).isEqualTo(110005);
        assertThat(eleventh.body().path("message").asText()).isEqualTo("请求过于频繁，请稍后重试");
        assertThat(eleventh.body().path("data").isNull()).isTrue();
        assertThat(sessionCount(userId, null)).isZero();
        assertThat(lastFailureReason()).isEqualTo("请求过于频繁");
        assertThat(failedAttemptCount(userId)).isZero();

        clock.advance(Duration.ofSeconds(61));
        String afterWindowCaptchaId = issueCaptchaData().path("captchaId").asText();
        HttpResult recovered = login(VALID_ACCOUNT, validPassword, afterWindowCaptchaId, FIXED_CAPTCHA_CODE);

        assertThat(recovered.status()).isEqualTo(200);
        assertThat(recovered.body().path("code").asInt()).isZero();
        assertThat(recovered.body().path("data").path("token").asText()).isNotBlank();
        assertThat(sessionCount(userId, 1)).isEqualTo(1);
    }

    @Test
    @Tag("AC-AUTH-01-20")
    void sourceIpRateLimitTwentyFirstRejectedAcrossAccounts() {
        String sharedPassword = newTestPassword();
        String wrongPassword = newTestPassword();
        for (int index = 1; index <= 21; index++) {
            seedEnabledUser("ipuser" + index, "用户" + index, sharedPassword);
        }
        for (int index = 1; index <= 20; index++) {
            String captchaId = issueCaptchaData().path("captchaId").asText();
            HttpResult failed = login("ipuser" + index, wrongPassword, captchaId, FIXED_CAPTCHA_CODE);
            assertThat(failed.status()).isEqualTo(401);
            assertThat(failed.body().path("code").asInt()).isEqualTo(110002);
        }

        String captchaId = issueCaptchaData().path("captchaId").asText();
        HttpResult twentyFirst = login("ipuser21", sharedPassword, captchaId, FIXED_CAPTCHA_CODE);

        assertThat(twentyFirst.status()).isEqualTo(429);
        assertThat(twentyFirst.body().path("code").asInt()).isEqualTo(110005);
        assertThat(twentyFirst.body().path("message").asText()).isEqualTo("请求过于频繁，请稍后重试");
        assertThat(twentyFirst.body().path("data").isNull()).isTrue();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM auth_session", Integer.class)).isZero();
        assertThat(lastFailureReason()).isEqualTo("请求过于频繁");
    }

    @Test
    @Tag("AC-AUTH-01-05")
    void redisUnavailableFailsClosedWith100007() {
        String validPassword = newTestPassword();
        seedEnabledUser(VALID_ACCOUNT, VALID_REAL_NAME, validPassword);
        String captchaId = issueCaptchaData().path("captchaId").asText();
        HttpResult success = login(VALID_ACCOUNT, validPassword, captchaId, FIXED_CAPTCHA_CODE);
        assertThat(success.status()).isEqualTo(200);
        String token = success.body().path("data").path("token").asText();
        assertThat(token).isNotBlank();
        try {
            stopRedisContainer();
            HttpResult captchaUnavailable = postJson("/v1/auth/captcha", null, null, null);
            HttpResult loginUnavailable = login(VALID_ACCOUNT, validPassword, captchaId, FIXED_CAPTCHA_CODE);
            HttpResult sessionUnavailable = getJson("/v1/platform-probe/query", token, null);

            assertThat(captchaUnavailable.status()).isEqualTo(500);
            assertThat(captchaUnavailable.body().path("code").asInt()).isEqualTo(100007);
            assertThat(captchaUnavailable.body().path("message").asText()).isEqualTo("系统繁忙，请稍后重试");
            assertThat(captchaUnavailable.body().path("data").isNull()).isTrue();
            assertThat(loginUnavailable.status()).isEqualTo(500);
            assertThat(loginUnavailable.body().path("code").asInt()).isEqualTo(100007);
            assertThat(loginUnavailable.body().path("data").isNull()).isTrue();
            assertThat(sessionUnavailable.status()).isEqualTo(500);
            assertThat(sessionUnavailable.body().path("code").asInt()).isEqualTo(100007);
            assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM auth_session", Integer.class)).isEqualTo(1);
        } finally {
            startRedisContainer();
        }
        HttpResult captchaRecovered = postJson("/v1/auth/captcha", null, null, null);
        assertThat(captchaRecovered.status()).isEqualTo(200);
        assertThat(captchaRecovered.body().path("code").asInt()).isZero();
    }

    protected void lockAccountByFiveFailures(String loginAccount, String wrongPassword) {
        for (int attempt = 1; attempt <= 5; attempt++) {
            String captchaId = issueCaptchaData().path("captchaId").asText();
            HttpResult failure = login(loginAccount, wrongPassword, captchaId, FIXED_CAPTCHA_CODE);
            assertThat(failure.status()).isEqualTo(401);
            assertThat(failure.body().path("code").asInt()).isEqualTo(110002);
        }
    }

    protected int sessionCount(long userId, Integer status) {
        if (status == null) {
            return jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM auth_session WHERE user_id = ?", Integer.class, userId);
        }
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM auth_session WHERE user_id = ? AND session_status = ?",
                Integer.class, userId, status);
    }

    protected int loginSuccessLogCount(String loginAccount) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_login_log WHERE login_account = ? AND event_type = 1 AND result_status = 1",
                Integer.class, loginAccount);
    }

    protected int loginFailureLogCount() {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_login_log WHERE event_type = 2 AND result_status = 2", Integer.class);
    }

    private int loginLogColumnCount(String column, String value) {
        if (!List.of("login_account").contains(column)) {
            throw new IllegalArgumentException("不支持的列名");
        }
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_login_log WHERE " + column + " = ?", Integer.class, value);
    }

    protected String lastFailureReason() {
        return jdbcTemplate.queryForObject(
                "SELECT failure_reason FROM audit_login_log ORDER BY id DESC LIMIT 1", String.class);
    }

    protected int failedAttemptCount(long userId) {
        return jdbcTemplate.queryForObject(
                "SELECT failed_attempt_count FROM auth_credential WHERE user_id = ?", Integer.class, userId);
    }

    protected LocalDateTime lockUntil(long userId) {
        return jdbcTemplate.queryForObject(
                "SELECT lock_until_time FROM auth_credential WHERE user_id = ?", LocalDateTime.class, userId);
    }
}
