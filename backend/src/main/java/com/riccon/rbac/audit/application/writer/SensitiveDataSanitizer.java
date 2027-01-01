package com.riccon.rbac.audit.application.writer;

import java.util.regex.Pattern;

/**
 * 审计文本敏感值过滤器：剥离键值形式的密码、验证码、令牌等敏感片段并按字段上限截断。
 */
public final class SensitiveDataSanitizer {

    private static final String REDACTED = "[REDACTED]";
    private static final Pattern SENSITIVE_PAIR = Pattern.compile(
            "(?i)(password|captchaCode|captcha|token|secret|密码|验证码|令牌)\\s*[=:]\\s*[^\\s,;]+");

    private SensitiveDataSanitizer() {
    }

    /**
     * 过滤敏感键值片段并截断到指定最大长度，null 转为空串。
     */
    public static String sanitize(String value, int maxLength) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        String sanitized = SENSITIVE_PAIR.matcher(value).replaceAll("$1=" + REDACTED);
        return sanitized.length() <= maxLength ? sanitized : sanitized.substring(0, maxLength);
    }
}
