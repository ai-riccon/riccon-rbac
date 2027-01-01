package com.riccon.rbac.auth.application;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.Semaphore;

import org.springframework.stereotype.Service;

import com.riccon.rbac.auth.domain.CaptchaChallenge;
import com.riccon.rbac.auth.domain.CaptchaCodeGenerator;
import com.riccon.rbac.auth.domain.CaptchaImageGateway;
import com.riccon.rbac.auth.domain.CaptchaStore;
import com.riccon.rbac.auth.domain.RateLimiter;
import com.riccon.rbac.auth.domain.SecurityPolicy;
import com.riccon.rbac.auth.domain.TokenDigest;
import com.riccon.rbac.platform.config.PlatformProperties;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * 图形验证码应用服务：来源地址限流、单实例并发上限、摘要存储与一次性校验。
 */
@Service
public class CaptchaService {

    private static final int RATE_WINDOW_SECONDS = 60;
    private static final int SALT_BYTES = 16;
    private static final String CAPTCHA_RATE_KEY_PREFIX = "rbac:auth:captcha-rate:";

    private final PlatformProperties properties;
    private final SecurityPolicyProvider securityPolicyProvider;
    private final CaptchaCodeGenerator captchaCodeGenerator;
    private final CaptchaImageGateway captchaImageGateway;
    private final CaptchaStore captchaStore;
    private final RateLimiter rateLimiter;
    private final Clock clock;
    private final Semaphore concurrencyGuard;
    private final SecureRandom secureRandom = new SecureRandom();

    public CaptchaService(
            PlatformProperties properties,
            SecurityPolicyProvider securityPolicyProvider,
            CaptchaCodeGenerator captchaCodeGenerator,
            CaptchaImageGateway captchaImageGateway,
            CaptchaStore captchaStore,
            RateLimiter rateLimiter,
            Clock clock) {
        this.properties = properties;
        this.securityPolicyProvider = securityPolicyProvider;
        this.captchaCodeGenerator = captchaCodeGenerator;
        this.captchaImageGateway = captchaImageGateway;
        this.captchaStore = captchaStore;
        this.rateLimiter = rateLimiter;
        this.clock = clock;
        this.concurrencyGuard = new Semaphore(properties.getCaptchaMaxConcurrentGenerations());
    }

    /**
     * 生成一次性图形验证码，按来源地址限流并限制单实例并发生成数。
     */
    public CaptchaView createCaptcha(String sourceIp) {
        String rateKey = CAPTCHA_RATE_KEY_PREFIX + sourceIp;
        boolean allowed = rateLimiter.tryAcquire(
                rateKey, properties.getCaptchaGenerateLimitPerMinute(), RATE_WINDOW_SECONDS, clock.millis());
        if (!allowed) {
            throw new BusinessException(ApiErrorCode.AUTH_RATE_LIMITED);
        }
        if (!concurrencyGuard.tryAcquire()) {
            throw new BusinessException(ApiErrorCode.AUTH_RATE_LIMITED);
        }
        try {
            SecurityPolicy policy = securityPolicyProvider.currentPolicy();
            String captchaCode = captchaCodeGenerator.generate();
            String imageBase64 = captchaImageGateway.render(captchaCode);
            String captchaId = UUID.randomUUID().toString().replace("-", "");
            String salt = randomSalt();
            String digest = TokenDigest.sha256Hex(salt + ":" + normalizeCode(captchaCode));
            int expireSeconds = policy.captchaExpireMinutes() * 60;
            captchaStore.save(
                    captchaId,
                    new CaptchaChallenge(salt, digest, clock.millis()),
                    expireSeconds);
            return new CaptchaView(captchaId, imageBase64, expireSeconds);
        } finally {
            concurrencyGuard.release();
        }
    }

    /**
     * 校验并立即消费验证码：传入 captchaId 时无论校验成功或失败均删除 Redis 记录。
     */
    public boolean validateAndConsume(String captchaId, String captchaCode) {
        if (captchaId == null || captchaId.isBlank()) {
            return false;
        }
        CaptchaChallenge challenge = captchaStore.consume(captchaId).orElse(null);
        if (challenge == null) {
            return false;
        }
        if (captchaCode == null || captchaCode.isBlank()) {
            return false;
        }
        SecurityPolicy policy = securityPolicyProvider.currentPolicy();
        long expireMillis = policy.captchaExpireMinutes() * 60_000L;
        if (clock.millis() > challenge.issuedAtMillis() + expireMillis) {
            return false;
        }
        String digest = TokenDigest.sha256Hex(challenge.salt() + ":" + normalizeCode(captchaCode));
        return constantTimeEquals(challenge.digest(), digest);
    }

    private String normalizeCode(String captchaCode) {
        return captchaCode.trim().toUpperCase(Locale.ROOT);
    }

    private String randomSalt() {
        byte[] salt = new byte[SALT_BYTES];
        secureRandom.nextBytes(salt);
        return HexFormat.of().formatHex(salt);
    }

    private boolean constantTimeEquals(String left, String right) {
        try {
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
            return MessageDigest.isEqual(
                    messageDigest.digest(left.getBytes(StandardCharsets.UTF_8)),
                    messageDigest.digest(right.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 不可用", exception);
        }
    }
}
