package com.riccon.rbac.auth.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
     * 系统默认安全策略值（BR-AUTH-01-12 与 DB-RBAC-001 §3.2）。
     */
    public static SecurityPolicy defaults() {
        return new SecurityPolicy(8, 20, 3, 90, 30, 8, 5, 5, 15);
    }

    /**
     * 校验 9 项策略取值合法范围与最小长度不大于最大长度，非法时抛出携带具体字段消息的领域异常。
     */
    public void ensureValid() {
        List<String> violations = new ArrayList<>();
        validateRange(violations, "passwordMinLength", passwordMinLength, 6, 20);
        validateRange(violations, "passwordMaxLength", passwordMaxLength, 8, 32);
        validateRange(violations, "passwordRequiredCategories", passwordRequiredCategories, 2, 4);
        validateRange(violations, "passwordExpireDays", passwordExpireDays, 1, 365);
        validateRange(violations, "sessionIdleMinutes", sessionIdleMinutes, 5, 120);
        validateRange(violations, "sessionAbsoluteHours", sessionAbsoluteHours, 1, 24);
        validateRange(violations, "captchaExpireMinutes", captchaExpireMinutes, 1, 10);
        validateRange(violations, "loginFailThreshold", loginFailThreshold, 3, 10);
        validateRange(violations, "loginLockMinutes", loginLockMinutes, 1, 60);
        if (passwordMinLength > passwordMaxLength) {
            violations.add("passwordMinLength 不得大于 passwordMaxLength");
        }
        if (!violations.isEmpty()) {
            throw new SecurityPolicyRuleException("安全策略参数不合法：" + String.join("；", violations));
        }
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

    /**
     * 返回策略项编码到当前值的固定顺序映射，用于持久化按 policy_key 更新或插入。
     */
    public Map<String, Integer> toPolicyValues() {
        Map<String, Integer> values = new LinkedHashMap<>();
        values.put(KEY_PASSWORD_MIN_LENGTH, passwordMinLength);
        values.put(KEY_PASSWORD_MAX_LENGTH, passwordMaxLength);
        values.put(KEY_PASSWORD_REQUIRED_CATEGORIES, passwordRequiredCategories);
        values.put(KEY_PASSWORD_EXPIRE_DAYS, passwordExpireDays);
        values.put(KEY_SESSION_IDLE_MINUTES, sessionIdleMinutes);
        values.put(KEY_SESSION_ABSOLUTE_HOURS, sessionAbsoluteHours);
        values.put(KEY_CAPTCHA_EXPIRE_MINUTES, captchaExpireMinutes);
        values.put(KEY_LOGIN_FAIL_THRESHOLD, loginFailThreshold);
        values.put(KEY_LOGIN_LOCK_MINUTES, loginLockMinutes);
        return Collections.unmodifiableMap(values);
    }

    /**
     * 返回操作审计变更快照（camelCase 字段 + 集合版本号）。
     */
    public Map<String, Object> toSnapshot(int version) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("passwordMinLength", passwordMinLength);
        snapshot.put("passwordMaxLength", passwordMaxLength);
        snapshot.put("passwordRequiredCategories", passwordRequiredCategories);
        snapshot.put("passwordExpireDays", passwordExpireDays);
        snapshot.put("sessionIdleMinutes", sessionIdleMinutes);
        snapshot.put("sessionAbsoluteHours", sessionAbsoluteHours);
        snapshot.put("captchaExpireMinutes", captchaExpireMinutes);
        snapshot.put("loginFailThreshold", loginFailThreshold);
        snapshot.put("loginLockMinutes", loginLockMinutes);
        snapshot.put("version", version);
        return Collections.unmodifiableMap(snapshot);
    }

    private void validateRange(List<String> violations, String field, int value, int min, int max) {
        if (!inRange(value, min, max)) {
            violations.add(field + " 须在 " + min + " 至 " + max + " 范围内");
        }
    }

    private boolean inRange(int value, int min, int max) {
        return value >= min && value <= max;
    }
}
