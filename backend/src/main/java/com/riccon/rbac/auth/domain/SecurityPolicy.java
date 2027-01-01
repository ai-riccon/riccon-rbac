package com.riccon.rbac.auth.domain;

/**
 * 安全策略当前生效值，未保存策略项使用系统默认值，非法配置项保持默认值。
 */
public record SecurityPolicy(
        int passwordMinLength,
        int passwordMaxLength,
        int passwordRequiredCategories,
        int passwordExpireDays,
        int sessionIdleMinutes,
        int sessionAbsoluteHours,
        int captchaExpireMinutes,
        int loginFailThreshold,
        int loginLockMinutes) {

    public static final String KEY_PASSWORD_MIN_LENGTH = "password_min_length";
    public static final String KEY_PASSWORD_MAX_LENGTH = "password_max_length";
    public static final String KEY_PASSWORD_REQUIRED_CATEGORIES = "password_required_categories";
    public static final String KEY_PASSWORD_EXPIRE_DAYS = "password_expire_days";
    public static final String KEY_SESSION_IDLE_MINUTES = "session_idle_minutes";
    public static final String KEY_SESSION_ABSOLUTE_HOURS = "session_absolute_hours";
    public static final String KEY_CAPTCHA_EXPIRE_MINUTES = "captcha_expire_minutes";
    public static final String KEY_LOGIN_FAIL_THRESHOLD = "login_fail_threshold";
    public static final String KEY_LOGIN_LOCK_MINUTES = "login_lock_minutes";

    /**
     * 系统默认安全策略值（BR-AUTH-01-01 至 BR-AUTH-01-13 与 DB-RBAC-001 §3.2）。
     */
    public static SecurityPolicy defaults() {
        return new SecurityPolicy(8, 20, 3, 90, 30, 8, 5, 5, 15);
    }

    /**
     * 按策略项编码覆盖当前值；编码未知或值超出合法范围时保持原值。
     */
    public SecurityPolicy apply(String policyKey, int value) {
        if (policyKey == null) {
            return this;
        }
        return switch (policyKey) {
            case KEY_PASSWORD_MIN_LENGTH -> inRange(value, 6, 20)
                    ? new SecurityPolicy(value, passwordMaxLength, passwordRequiredCategories,
                            passwordExpireDays, sessionIdleMinutes, sessionAbsoluteHours,
                            captchaExpireMinutes, loginFailThreshold, loginLockMinutes)
                    : this;
            case KEY_PASSWORD_MAX_LENGTH -> inRange(value, 8, 32)
                    ? new SecurityPolicy(passwordMinLength, value, passwordRequiredCategories,
                            passwordExpireDays, sessionIdleMinutes, sessionAbsoluteHours,
                            captchaExpireMinutes, loginFailThreshold, loginLockMinutes)
                    : this;
            case KEY_PASSWORD_REQUIRED_CATEGORIES -> inRange(value, 2, 4)
                    ? new SecurityPolicy(passwordMinLength, passwordMaxLength, value,
                            passwordExpireDays, sessionIdleMinutes, sessionAbsoluteHours,
                            captchaExpireMinutes, loginFailThreshold, loginLockMinutes)
                    : this;
            case KEY_PASSWORD_EXPIRE_DAYS -> inRange(value, 1, 365)
                    ? new SecurityPolicy(passwordMinLength, passwordMaxLength, passwordRequiredCategories,
                            value, sessionIdleMinutes, sessionAbsoluteHours,
                            captchaExpireMinutes, loginFailThreshold, loginLockMinutes)
                    : this;
            case KEY_SESSION_IDLE_MINUTES -> inRange(value, 5, 120)
                    ? new SecurityPolicy(passwordMinLength, passwordMaxLength, passwordRequiredCategories,
                            passwordExpireDays, value, sessionAbsoluteHours,
                            captchaExpireMinutes, loginFailThreshold, loginLockMinutes)
                    : this;
            case KEY_SESSION_ABSOLUTE_HOURS -> inRange(value, 1, 24)
                    ? new SecurityPolicy(passwordMinLength, passwordMaxLength, passwordRequiredCategories,
                            passwordExpireDays, sessionIdleMinutes, value,
                            captchaExpireMinutes, loginFailThreshold, loginLockMinutes)
                    : this;
            case KEY_CAPTCHA_EXPIRE_MINUTES -> inRange(value, 1, 10)
                    ? new SecurityPolicy(passwordMinLength, passwordMaxLength, passwordRequiredCategories,
                            passwordExpireDays, sessionIdleMinutes, sessionAbsoluteHours,
                            value, loginFailThreshold, loginLockMinutes)
                    : this;
            case KEY_LOGIN_FAIL_THRESHOLD -> inRange(value, 3, 10)
                    ? new SecurityPolicy(passwordMinLength, passwordMaxLength, passwordRequiredCategories,
                            passwordExpireDays, sessionIdleMinutes, sessionAbsoluteHours,
                            captchaExpireMinutes, value, loginLockMinutes)
                    : this;
            case KEY_LOGIN_LOCK_MINUTES -> inRange(value, 1, 60)
                    ? new SecurityPolicy(passwordMinLength, passwordMaxLength, passwordRequiredCategories,
                            passwordExpireDays, sessionIdleMinutes, sessionAbsoluteHours,
                            captchaExpireMinutes, loginFailThreshold, value)
                    : this;
            default -> this;
        };
    }

    private boolean inRange(int value, int min, int max) {
        return value >= min && value <= max;
    }
}
