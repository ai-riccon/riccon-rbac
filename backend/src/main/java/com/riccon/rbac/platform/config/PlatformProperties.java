package com.riccon.rbac.platform.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

/**
 * 平台支撑层配置属性，密钥与阈值从受控环境变量注入。
 */
@Validated
@ConfigurationProperties(prefix = "riccon.platform")
public class PlatformProperties {

    @NotBlank
    private String idempotencyHmacSecret;

    @Min(1)
    @Max(1000)
    private int captchaGenerateLimitPerMinute = 30;

    @Min(1)
    @Max(200)
    private int captchaMaxConcurrentGenerations = 20;

    @Min(1)
    @Max(1000)
    private int loginAccountRateLimitPerMinute = 10;

    @Min(1)
    @Max(1000)
    private int loginIpRateLimitPerMinute = 20;

    @Min(1)
    @Max(3600)
    private int loginRateWindowSeconds = 60;

    private boolean trustedProxyEnabled = false;

    @Min(1000)
    private long idempotencyCleanupIntervalMs = 60000L;

    public String getIdempotencyHmacSecret() {
        return idempotencyHmacSecret;
    }

    public void setIdempotencyHmacSecret(String idempotencyHmacSecret) {
        this.idempotencyHmacSecret = idempotencyHmacSecret;
    }

    public int getCaptchaGenerateLimitPerMinute() {
        return captchaGenerateLimitPerMinute;
    }

    public void setCaptchaGenerateLimitPerMinute(int captchaGenerateLimitPerMinute) {
        this.captchaGenerateLimitPerMinute = captchaGenerateLimitPerMinute;
    }

    public int getCaptchaMaxConcurrentGenerations() {
        return captchaMaxConcurrentGenerations;
    }

    public void setCaptchaMaxConcurrentGenerations(int captchaMaxConcurrentGenerations) {
        this.captchaMaxConcurrentGenerations = captchaMaxConcurrentGenerations;
    }

    public int getLoginAccountRateLimitPerMinute() {
        return loginAccountRateLimitPerMinute;
    }

    public void setLoginAccountRateLimitPerMinute(int loginAccountRateLimitPerMinute) {
        this.loginAccountRateLimitPerMinute = loginAccountRateLimitPerMinute;
    }

    public int getLoginIpRateLimitPerMinute() {
        return loginIpRateLimitPerMinute;
    }

    public void setLoginIpRateLimitPerMinute(int loginIpRateLimitPerMinute) {
        this.loginIpRateLimitPerMinute = loginIpRateLimitPerMinute;
    }

    public int getLoginRateWindowSeconds() {
        return loginRateWindowSeconds;
    }

    public void setLoginRateWindowSeconds(int loginRateWindowSeconds) {
        this.loginRateWindowSeconds = loginRateWindowSeconds;
    }

    public boolean isTrustedProxyEnabled() {
        return trustedProxyEnabled;
    }

    public void setTrustedProxyEnabled(boolean trustedProxyEnabled) {
        this.trustedProxyEnabled = trustedProxyEnabled;
    }

    public long getIdempotencyCleanupIntervalMs() {
        return idempotencyCleanupIntervalMs;
    }

    public void setIdempotencyCleanupIntervalMs(long idempotencyCleanupIntervalMs) {
        this.idempotencyCleanupIntervalMs = idempotencyCleanupIntervalMs;
    }
}
