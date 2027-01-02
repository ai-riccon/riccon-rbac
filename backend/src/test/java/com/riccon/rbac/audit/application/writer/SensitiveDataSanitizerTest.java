package com.riccon.rbac.audit.application.writer;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * 审计敏感值过滤补充单元测试：覆盖 JSON 键值、BCrypt 散列与既有键值格式。
 */
class SensitiveDataSanitizerTest {

    @Test
    void sanitizeRedactsJsonSensitiveFields() {
        String sanitized = SensitiveDataSanitizer.sanitize(
                "{\"user\":\"zhangsan\",\"password\":\"Secret123\",\"captchaCode\":\"AB12\",\"token\":\"tok-1\"}",
                500);

        assertThat(sanitized)
                .doesNotContain("Secret123", "AB12", "tok-1")
                .contains("\"password\":\"[REDACTED]\"")
                .contains("\"captchaCode\":\"[REDACTED]\"")
                .contains("\"token\":\"[REDACTED]\"")
                .contains("\"user\":\"zhangsan\"");
    }

    @Test
    void sanitizeRedactsBcryptHashAndPreservesSafeText() {
        String hash = "$2a$10$abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ01234";
        String sanitized = SensitiveDataSanitizer.sanitize("密码错误 hash=" + hash + " 失败原因保留", 500);

        assertThat(sanitized).doesNotContain(hash).contains("[REDACTED]").contains("密码错误");
        assertThat(SensitiveDataSanitizer.sanitize("密码错误 password=secret123, token:abc; 验证码无效", 500))
                .isEqualTo("密码错误 password=[REDACTED], token=[REDACTED]; 验证码无效");
    }

    @Test
    void sanitizeHandlesNullAndTruncation() {
        assertThat(SensitiveDataSanitizer.sanitize(null, 10)).isEmpty();
        assertThat(SensitiveDataSanitizer.sanitize("abcdefghijklmno", 10)).isEqualTo("abcdefghij");
    }
}
