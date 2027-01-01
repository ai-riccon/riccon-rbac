package com.riccon.rbac.auth.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.riccon.rbac.auth.application.AuthTestDoubles.FakeCaptchaImageGateway;
import com.riccon.rbac.auth.application.AuthTestDoubles.FixedCaptchaCodeGenerator;
import com.riccon.rbac.auth.application.AuthTestDoubles.InMemoryCaptchaStore;
import com.riccon.rbac.auth.application.AuthTestDoubles.InMemoryRateLimiter;
import com.riccon.rbac.auth.application.AuthTestDoubles.InMemorySecurityPolicyRepository;
import com.riccon.rbac.auth.domain.CaptchaChallenge;
import com.riccon.rbac.platform.MutableClock;
import com.riccon.rbac.platform.config.PlatformProperties;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * 图形验证码应用服务纯内存单元测试。
 */
class CaptchaServiceTest {

    private static final Instant BASE_INSTANT = Instant.parse("2027-01-01T02:00:00Z");
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private MutableClock clock;
    private InMemoryCaptchaStore captchaStore;
    private InMemoryRateLimiter rateLimiter;
    private InMemorySecurityPolicyRepository policyRepository;
    private CaptchaService captchaService;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(BASE_INSTANT, ZONE);
        captchaStore = new InMemoryCaptchaStore();
        rateLimiter = new InMemoryRateLimiter();
        policyRepository = new InMemorySecurityPolicyRepository();
        PlatformProperties properties = new PlatformProperties();
        properties.setIdempotencyHmacSecret("unit-test-secret");
        properties.setCaptchaGenerateLimitPerMinute(30);
        properties.setCaptchaMaxConcurrentGenerations(20);
        SecurityPolicyProvider policyProvider = new SecurityPolicyProvider(policyRepository);
        captchaService = new CaptchaService(
                properties,
                policyProvider,
                new FixedCaptchaCodeGenerator("AB12"),
                new FakeCaptchaImageGateway("BASE64PNG"),
                captchaStore,
                rateLimiter,
                clock);
    }

    @Test
    void createCaptchaAppliesRateLimitStoresSaltedDigestAndReturnsPng() {
        CaptchaView view = captchaService.createCaptcha("10.0.0.1");

        assertThat(view.captchaId()).hasSize(32);
        assertThat(view.imageBase64()).isEqualTo("BASE64PNG");
        assertThat(view.expireSeconds()).isEqualTo(300);
        assertThat(rateLimiter.lastKey()).isEqualTo("rbac:auth:captcha-rate:10.0.0.1");
        assertThat(rateLimiter.lastLimit()).isEqualTo(30);
        assertThat(rateLimiter.lastWindowSeconds()).isEqualTo(60);
        CaptchaChallenge challenge = captchaStore.challenges().get(view.captchaId());
        assertThat(challenge).isNotNull();
        assertThat(challenge.salt()).hasSize(32);
        assertThat(challenge.digest()).hasSize(64).doesNotContain("AB12");
        assertThat(challenge.issuedAtMillis()).isEqualTo(BASE_INSTANT.toEpochMilli());
        assertThat(captchaStore.ttls()).containsExactly(300);
    }

    @Test
    void createCaptchaUsesConfiguredExpireMinutesFromSecurityPolicy() {
        policyRepository.put("captcha_expire_minutes", 10);

        CaptchaView view = captchaService.createCaptcha("10.0.0.1");

        assertThat(view.expireSeconds()).isEqualTo(600);
        assertThat(captchaStore.ttls()).containsExactly(600);
    }

    @Test
    void createCaptchaRejectsWhenRateLimitExceededWithoutGeneratingImage() {
        rateLimiter.setAllowed(false);

        assertThatThrownBy(() -> captchaService.createCaptcha("10.0.0.1"))
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.getErrorCode().getCode()).isEqualTo(110005));
        assertThat(captchaStore.challenges()).isEmpty();
    }

    @Test
    void createCaptchaFailsClosedWith100007WhenRedisUnavailable() {
        captchaStore.setFailOnSave(true);

        assertThatThrownBy(() -> captchaService.createCaptcha("10.0.0.1"))
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.getErrorCode().getCode()).isEqualTo(100007));
        assertThat(captchaStore.challenges()).isEmpty();
    }

    @Test
    void validateAndConsumeAcceptsMatchingCodeOnceAndConsumesChallenge() {
        String captchaId = captchaService.createCaptcha("10.0.0.1").captchaId();

        boolean first = captchaService.validateAndConsume(captchaId, "ab12");
        boolean second = captchaService.validateAndConsume(captchaId, "AB12");

        assertThat(first).isTrue();
        assertThat(second).isFalse();
        assertThat(captchaStore.challenges()).isEmpty();
        assertThat(captchaStore.consumeCalls()).isEqualTo(2);
    }

    @Test
    void validateAndConsumeRejectsMismatchMissingCodeAndExpiredCaptcha() {
        String mismatchId = captchaService.createCaptcha("10.0.0.1").captchaId();
        boolean mismatched = captchaService.validateAndConsume(mismatchId, "ZZ99");
        String missingCodeId = captchaService.createCaptcha("10.0.0.1").captchaId();
        boolean missingCode = captchaService.validateAndConsume(missingCodeId, " ");
        String expiredId = captchaService.createCaptcha("10.0.0.1").captchaId();
        clock.advance(Duration.ofMinutes(6));
        boolean expired = captchaService.validateAndConsume(expiredId, "AB12");

        assertThat(mismatched).isFalse();
        assertThat(missingCode).isFalse();
        assertThat(expired).isFalse();
        assertThat(captchaService.validateAndConsume("", "AB12")).isFalse();
        assertThat(captchaStore.challenges()).isEmpty();
    }

    @Test
    void validateAndConsumeFailsClosedWith100007WhenRedisUnavailable() {
        String captchaId = captchaService.createCaptcha("10.0.0.1").captchaId();
        captchaStore.setFailOnConsume(true);

        assertThatThrownBy(() -> captchaService.validateAndConsume(captchaId, "AB12"))
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.getErrorCode().getCode()).isEqualTo(100007));
    }
}
