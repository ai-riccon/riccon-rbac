package com.riccon.rbac.auth.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * 登录失败日志原因文案枚举单元测试。
 */
class LoginFailureReasonTest {

    @Test
    void allFailureReasonsMatchAuditAndUiCopy() {
        assertThat(LoginFailureReason.CAPTCHA_INVALID.getReason()).isEqualTo("验证码无效或已过期");
        assertThat(LoginFailureReason.WRONG_PASSWORD.getReason()).isEqualTo("密码错误");
        assertThat(LoginFailureReason.BAD_CREDENTIALS.getReason()).isEqualTo("账号或密码错误");
        assertThat(LoginFailureReason.ACCOUNT_DISABLED.getReason()).isEqualTo("账号已停用");
        assertThat(LoginFailureReason.ACCOUNT_LOCKED.getReason()).isEqualTo("账号已锁定");
        assertThat(LoginFailureReason.RATE_LIMITED.getReason()).isEqualTo("请求过于频繁");
        assertThat(LoginFailureReason.SERVICE_BUSY.getReason()).isEqualTo("系统繁忙");
        assertThat(LoginFailureReason.values()).hasSize(7);
    }
}
