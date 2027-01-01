package com.riccon.rbac.auth.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.riccon.rbac.audit.api.AuditConstants;
import com.riccon.rbac.audit.api.LoginLogCommand;
import com.riccon.rbac.auth.application.AuthTestDoubles.CapturingAuditWriter;
import com.riccon.rbac.auth.application.AuthTestDoubles.FakeCaptchaImageGateway;
import com.riccon.rbac.auth.application.AuthTestDoubles.FixedCaptchaCodeGenerator;
import com.riccon.rbac.auth.application.AuthTestDoubles.FixedPasswordVerifier;
import com.riccon.rbac.auth.application.AuthTestDoubles.FixedTokenGenerator;
import com.riccon.rbac.auth.application.AuthTestDoubles.InMemoryCaptchaStore;
import com.riccon.rbac.auth.application.AuthTestDoubles.InMemoryCredentialRepository;
import com.riccon.rbac.auth.application.AuthTestDoubles.InMemoryLoginRateLimiter;
import com.riccon.rbac.auth.application.AuthTestDoubles.InMemoryRateLimiter;
import com.riccon.rbac.auth.application.AuthTestDoubles.InMemorySecurityPolicyRepository;
import com.riccon.rbac.auth.application.AuthTestDoubles.InMemoryUserQueryApi;
import com.riccon.rbac.auth.application.AuthTestDoubles.NoOpTransactionManager;
import com.riccon.rbac.auth.domain.Credential;
import com.riccon.rbac.auth.domain.TokenDigest;
import com.riccon.rbac.platform.MutableClock;
import com.riccon.rbac.platform.config.PlatformProperties;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * 登录认证应用服务纯内存单元测试，验证校验顺序、失败计数锁定、会话写入与补偿分支。
 */
class LoginServiceTest {

    private static final Instant BASE_INSTANT = Instant.parse("2027-01-01T02:00:00Z");
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final String ACCOUNT = "zhangsan";
    private static final String RIGHT_PASSWORD = "right-pass";
    private static final String PASSWORD_HASH = "hash";
    private static final String FIXED_TOKEN = "fixed-token-value";

    private MutableClock clock;
    private InMemoryUserQueryApi userQueryApi;
    private InMemoryCredentialRepository credentialRepository;
    private InMemorySessionRepository sessionRepository;
    private InMemoryActiveSessionStore activeSessionStore;
    private CapturingAuditWriter auditWriter;
    private InMemoryCaptchaStore captchaStore;
    private InMemoryLoginRateLimiter loginRateLimiter;
    private CaptchaService captchaService;
    private LoginService loginService;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(BASE_INSTANT, ZONE);
        userQueryApi = new InMemoryUserQueryApi();
        userQueryApi.addUser(10L, ACCOUNT, "张三", 1);
        userQueryApi.addUser(11L, "lisi", "李四", 2);
        credentialRepository = new InMemoryCredentialRepository(defaultCredential(0, null, false, now()));
        sessionRepository = new InMemorySessionRepository();
        activeSessionStore = new InMemoryActiveSessionStore();
        auditWriter = new CapturingAuditWriter();
        captchaStore = new InMemoryCaptchaStore();
        loginRateLimiter = new InMemoryLoginRateLimiter();
        PlatformProperties properties = new PlatformProperties();
        properties.setIdempotencyHmacSecret("unit-test-secret");
        properties.setCaptchaGenerateLimitPerMinute(30);
        properties.setCaptchaMaxConcurrentGenerations(20);
        properties.setLoginAccountRateLimitPerMinute(10);
        properties.setLoginIpRateLimitPerMinute(20);
        properties.setLoginRateWindowSeconds(60);
        SecurityPolicyProvider policyProvider =
                new SecurityPolicyProvider(new InMemorySecurityPolicyRepository());
        captchaService = new CaptchaService(
                properties,
                policyProvider,
                new FixedCaptchaCodeGenerator("AB12"),
                new FakeCaptchaImageGateway("BASE64"),
                captchaStore,
                new InMemoryRateLimiter(),
                clock);
        LoginRateLimitService loginRateLimitService =
                new LoginRateLimitService(loginRateLimiter, properties, clock);
        loginService = new LoginService(
                loginRateLimitService,
                captchaService,
                userQueryApi,
                credentialRepository,
                sessionRepository,
                activeSessionStore,
                auditWriter,
                new FixedPasswordVerifier(RIGHT_PASSWORD, PASSWORD_HASH),
                policyProvider,
                new FixedTokenGenerator(FIXED_TOKEN),
                clock,
                new NoOpTransactionManager());
    }

    @Test
    void loginSuccessResetsFailCountCreatesSessionAndWritesSuccessLog() {
        credentialRepository.setCredential(defaultCredential(3, null, false, now()));

        LoginView view = loginWithFreshCaptcha(ACCOUNT, RIGHT_PASSWORD);

        assertThat(view.token()).isEqualTo(FIXED_TOKEN);
        assertThat(view.expiresAt()).isEqualTo("2027-01-01T18:00:00+08:00");
        assertThat(view.passwordChangeRequired()).isFalse();
        assertThat(view.passwordExpired()).isFalse();
        assertThat(view.user().loginAccount()).isEqualTo("z***n");
        assertThat(view.user().realName()).isEqualTo("张*");
        assertThat(credentialRepository.current().failedAttemptCount()).isZero();
        assertThat(credentialRepository.current().lockUntilTime()).isNull();
        assertThat(sessionRepository.sessions()).hasSize(1);
        assertThat(sessionRepository.sessions().get(0).sessionStatus()).isEqualTo(1);
        String digest = TokenDigest.sha256Hex(FIXED_TOKEN);
        assertThat(activeSessionStore.values()).containsKey(digest);
        assertThat(activeSessionStore.ttls().get(digest)).isEqualTo(1800L);
        LoginLogCommand log = auditWriter.loginLogs().get(0);
        assertThat(log.eventType()).isEqualTo(AuditConstants.LOGIN_EVENT_SUCCESS);
        assertThat(log.resultStatus()).isEqualTo(AuditConstants.RESULT_SUCCESS);
        assertThat(log.failureReason()).isEmpty();
        assertThat(log.loginAccount()).isEqualTo(ACCOUNT);
    }

    @Test
    void loginSuccessReportsPasswordExpiredAndChangeRequiredFlags() {
        credentialRepository.setCredential(
                defaultCredential(0, null, true, now().minusDays(91)));

        LoginView view = loginWithFreshCaptcha(ACCOUNT, RIGHT_PASSWORD);

        assertThat(view.passwordChangeRequired()).isTrue();
        assertThat(view.passwordExpired()).isTrue();
    }

    @Test
    void loginReportsPasswordExpiredWhenReachingExactlyNinetyDays() {
        credentialRepository.setCredential(
                defaultCredential(0, null, false, now().minusDays(90)));

        LoginView view = loginWithFreshCaptcha(ACCOUNT, RIGHT_PASSWORD);

        assertThat(view.passwordExpired()).isTrue();
        assertThat(view.passwordChangeRequired()).isFalse();
    }

    @Test
    void loginReportsPasswordNotExpiredAtEightyNineDays() {
        credentialRepository.setCredential(
                defaultCredential(0, null, false, now().minusDays(89)));

        LoginView view = loginWithFreshCaptcha(ACCOUNT, RIGHT_PASSWORD);

        assertThat(view.passwordExpired()).isFalse();
    }

    @Test
    void wrongPasswordIncrementsFailCountAndWritesPasswordErrorLog() {
        String wrongPassword = "wrong-pass";
        String captchaId = NEW_CAPTCHA();

        assertThatThrownBy(() -> loginService.login(ACCOUNT, wrongPassword, captchaId, "AB12", "10.0.0.1"))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getErrorCode()).isEqualTo(ApiErrorCode.AUTH_BAD_CREDENTIALS);
                    assertThat(exception.getMessage()).isEqualTo("账号或密码错误");
                });
        assertThat(credentialRepository.current().failedAttemptCount()).isEqualTo(1);
        assertThat(credentialRepository.current().lockUntilTime()).isNull();
        assertThat(sessionRepository.sessions()).isEmpty();
        LoginLogCommand log = auditWriter.loginLogs().get(0);
        assertThat(log.eventType()).isEqualTo(AuditConstants.LOGIN_EVENT_FAILURE);
        assertThat(log.failureReason()).isEqualTo("密码错误");
    }

    @Test
    void fifthWrongPasswordLocksAccountForConfiguredMinutes() {
        for (int attempt = 1; attempt <= 5; attempt++) {
            String captchaId = NEW_CAPTCHA();
            assertThatThrownBy(() -> loginService.login(
                    ACCOUNT, "wrong-pass", captchaId, "AB12", "10.0.0.1"))
                    .isInstanceOf(BusinessException.class);
        }

        assertThat(credentialRepository.current().failedAttemptCount()).isEqualTo(5);
        assertThat(credentialRepository.current().lockUntilTime()).isEqualTo(now().plusMinutes(15));
    }

    @Test
    void lockedAccountRejectedWithoutExtendingLockEvenWithCorrectPassword() {
        LocalDateTime lockUntil = now().plusMinutes(10);
        credentialRepository.setCredential(defaultCredential(5, lockUntil, false, now()));
        String captchaId = NEW_CAPTCHA();

        assertThatThrownBy(() -> loginService.login(ACCOUNT, RIGHT_PASSWORD, captchaId, "AB12", "10.0.0.1"))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getErrorCode()).isEqualTo(ApiErrorCode.AUTH_ACCOUNT_LOCKED);
                    assertThat(exception.getMessage()).isEqualTo("账号已锁定，剩余 10 分钟");
                });
        assertThat(credentialRepository.current().lockUntilTime()).isEqualTo(lockUntil);
        assertThat(credentialRepository.current().failedAttemptCount()).isEqualTo(5);
        assertThat(sessionRepository.sessions()).isEmpty();
        assertThat(auditWriter.loginLogs().get(0).failureReason()).isEqualTo("账号已锁定");
    }

    @Test
    void expiredLockWithWrongPasswordRestartsFailCountFromOneAndClearsLock() {
        credentialRepository.setCredential(
                defaultCredential(5, now().minusMinutes(1), false, now()));
        String captchaId = NEW_CAPTCHA();

        assertThatThrownBy(() -> loginService.login(ACCOUNT, "wrong-pass", captchaId, "AB12", "10.0.0.1"))
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.getErrorCode()).isEqualTo(ApiErrorCode.AUTH_BAD_CREDENTIALS));
        assertThat(credentialRepository.current().failedAttemptCount()).isEqualTo(1);
        assertThat(credentialRepository.current().lockUntilTime()).isNull();
    }

    @Test
    void rateLimitRejectedBeforeCaptchaConsumeAndBeforeUserLookup() {
        loginRateLimiter.setAllowed(false);

        assertThatThrownBy(() -> loginService.login(ACCOUNT, RIGHT_PASSWORD, "any-captcha", "AB12", "10.0.0.1"))
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.getErrorCode()).isEqualTo(ApiErrorCode.AUTH_RATE_LIMITED));
        assertThat(captchaStore.consumeCalls()).isZero();
        assertThat(userQueryApi.findByLoginAccountCalls()).isZero();
        assertThat(sessionRepository.sessions()).isEmpty();
        assertThat(auditWriter.loginLogs().get(0).failureReason()).isEqualTo("请求过于频繁");
    }

    @Test
    void invalidCaptchaRejectedBeforeUserLookupAndDoesNotChangeFailCount() {
        assertThatThrownBy(() -> loginService.login(ACCOUNT, RIGHT_PASSWORD, "missing-captcha", "AB12", "10.0.0.1"))
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.getErrorCode()).isEqualTo(ApiErrorCode.AUTH_CAPTCHA_INVALID));
        assertThat(captchaStore.consumeCalls()).isEqualTo(1);
        assertThat(userQueryApi.findByLoginAccountCalls()).isZero();
        assertThat(credentialRepository.current().failedAttemptCount()).isZero();
        assertThat(auditWriter.loginLogs().get(0).failureReason()).isEqualTo("验证码无效或已过期");
    }

    @Test
    void missingAccountRejectedWithGenericErrorAndWritesGenericFailureReason() {
        String captchaId = NEW_CAPTCHA();

        assertThatThrownBy(() -> loginService.login("missing-user", RIGHT_PASSWORD, captchaId, "AB12", "10.0.0.1"))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getErrorCode()).isEqualTo(ApiErrorCode.AUTH_BAD_CREDENTIALS);
                    assertThat(exception.getMessage()).isEqualTo("账号或密码错误");
                });
        assertThat(auditWriter.loginLogs().get(0).failureReason()).isEqualTo("账号或密码错误");
        assertThat(sessionRepository.sessions()).isEmpty();
    }

    @Test
    void disabledAccountRejectedBeforePasswordVerification() {
        String captchaId = NEW_CAPTCHA();

        assertThatThrownBy(() -> loginService.login("lisi", RIGHT_PASSWORD, captchaId, "AB12", "10.0.0.1"))
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.getErrorCode()).isEqualTo(ApiErrorCode.AUTH_ACCOUNT_DISABLED));
        assertThat(auditWriter.loginLogs().get(0).failureReason()).isEqualTo("账号已停用");
        assertThat(sessionRepository.sessions()).isEmpty();
    }

    @Test
    void redisSessionWriteFailureFailsClosedAs100007WithoutPersistingSession() {
        activeSessionStore.setFailOnSave(true);

        assertThatThrownBy(() -> loginWithFreshCaptcha(ACCOUNT, RIGHT_PASSWORD))
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.getErrorCode()).isEqualTo(ApiErrorCode.COMMON_SERVICE_BUSY));
        assertThat(sessionRepository.sessions()).isEmpty();
        assertThat(auditWriter.loginLogs()).isEmpty();
        assertThat(credentialRepository.current().failedAttemptCount()).isZero();
    }

    @Test
    void databaseFailureCompensatesRedisSessionAndRethrows() {
        sessionRepository.setFailOnInsert(true);

        assertThatThrownBy(() -> loginWithFreshCaptcha(ACCOUNT, RIGHT_PASSWORD))
                .isInstanceOf(IllegalStateException.class);
        assertThat(activeSessionStore.deleted()).containsExactly(TokenDigest.sha256Hex(FIXED_TOKEN));
        assertThat(sessionRepository.sessions()).isEmpty();
    }

    @Test
    void failureLogWriteFailureDoesNotOverrideOriginalBusinessError() {
        auditWriter.setFailOnLoginLog(true);
        String captchaId = NEW_CAPTCHA();

        assertThatThrownBy(() -> loginService.login(ACCOUNT, "wrong-pass", captchaId, "AB12", "10.0.0.1"))
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.getErrorCode()).isEqualTo(ApiErrorCode.AUTH_BAD_CREDENTIALS));
        assertThat(credentialRepository.current().failedAttemptCount()).isEqualTo(1);
    }

    @Test
    void expiredLockAllowsSuccessfulLoginAfterFifteenMinutes() {
        credentialRepository.setCredential(
                defaultCredential(5, now().plusMinutes(15), false, now()));
        clock.advance(Duration.ofMinutes(15));

        LoginView view = loginWithFreshCaptcha(ACCOUNT, RIGHT_PASSWORD);

        assertThat(view.token()).isEqualTo(FIXED_TOKEN);
        assertThat(credentialRepository.current().failedAttemptCount()).isZero();
        assertThat(credentialRepository.current().lockUntilTime()).isNull();
    }

    private LoginView loginWithFreshCaptcha(String account, String rawPassword) {
        String captchaId = NEW_CAPTCHA();
        return loginService.login(account, rawPassword, captchaId, "AB12", "10.0.0.1");
    }

    private String NEW_CAPTCHA() {
        return captchaService.createCaptcha("10.0.0.1").captchaId();
    }

    private LocalDateTime now() {
        return LocalDateTime.ofInstant(clock.instant(), ZONE);
    }

    private Credential defaultCredential(
            int failedCount, LocalDateTime lockUntil, boolean changeRequired, LocalDateTime changedTime) {
        return new Credential(
                5L, 10L, PASSWORD_HASH, changedTime, failedCount, lockUntil, changeRequired, 0);
    }
}
