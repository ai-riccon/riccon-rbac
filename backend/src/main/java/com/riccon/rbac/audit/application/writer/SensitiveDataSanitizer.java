package com.riccon.rbac.audit.application.writer;

import java.util.regex.Pattern;

/**
 * 审计文本敏感值过滤器：剥离键值/JSON 形式的密码、验证码、令牌与 BCrypt 散列并按字段上限截断。
 */
public final class SensitiveDataSanitizer {

    private static final String REDACTED = "[REDACTED]";
    private static final Pattern JSON_SENSITIVE = Pattern.compile(
            "(?i)(\"(?:password|passwordHash|captchaCode|captcha|token|secret|密码|验证码|令牌)\"\\s*:\\s*)"
                    + "(\"[^\"]*\"|[^,}\\s]+)");
    private static final Pattern SENSITIVE_PAIR = Pattern.compile(
            "(?i)(password|captchaCode|captcha|token|secret|密码|验证码|令牌)\\s*[=:]\\s*[^\\s,;]+");
    private static final Pattern BCRYPT_HASH = Pattern.compile("\\$2[aby]\\$\\d{2}\\$[./A-Za-z0-9]{53}");

    private SensitiveDataSanitizer() {
    }

    /**
     * 过滤敏感键值/JSON 字段与 BCrypt 散列并截断到指定最大长度，null 转为空串。
     */
    public static String sanitize(String value, int maxLength) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        String sanitized = JSON_SENSITIVE.matcher(value).replaceAll("$1\"" + REDACTED + "\"");
        sanitized = SENSITIVE_PAIR.matcher(sanitized).replaceAll("$1=" + REDACTED);
        sanitized = BCRYPT_HASH.matcher(sanitized).replaceAll(REDACTED);
        return sanitized.length() <= maxLength ? sanitized : sanitized.substring(0, maxLength);
    }
}
