package com.riccon.rbac.platform;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.riccon.rbac.audit.application.writer.SensitiveDataSanitizer;

/**
 * 审计文本敏感值过滤单元测试。
 */
class AuditSanitizerTest {

    @Test
    void sanitizerRedactsSensitiveKeyValuePairsWithoutDroppingSafeText() {
        String sanitized = SensitiveDataSanitizer.sanitize(
                "密码错误 password=secret123, token:abc; 验证码无效", 500);

        assertThat(sanitized).isEqualTo("密码错误 password=[REDACTED], token=[REDACTED]; 验证码无效");
    }

    @Test
    void sanitizerReturnsEmptyForNullAndTruncatesToMaxLength() {
        assertThat(SensitiveDataSanitizer.sanitize(null, 10)).isEmpty();
        assertThat(SensitiveDataSanitizer.sanitize("abcdefghijklmno", 10)).isEqualTo("abcdefghij");
    }
}
