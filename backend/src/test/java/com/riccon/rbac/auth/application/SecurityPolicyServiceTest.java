package com.riccon.rbac.auth.application;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.riccon.rbac.auth.domain.SecurityPolicyRuleException;

/**
 * 安全策略应用服务异常转换单元测试：领域规则异常转为 110013 且保留原始 cause。
 */
class SecurityPolicyServiceTest {

    @Test
    void translateRuleExceptionPreservesOriginalCauseAndMessage() {
        SecurityPolicyRuleException cause =
                new SecurityPolicyRuleException("安全策略参数不合法：passwordExpireDays 须在 1 至 365 范围内");

        RuntimeException translated = SecurityPolicyService.translate(cause);

        assertThat(translated)
                .isInstanceOf(SecurityPolicyOperationException.class)
                .hasMessage(cause.getMessage())
                .hasCause(cause);
        assertThat(((SecurityPolicyOperationException) translated).getCode()).isEqualTo(110013);
        assertThat(((SecurityPolicyOperationException) translated).getHttpStatus()).isEqualTo(400);
    }
}
