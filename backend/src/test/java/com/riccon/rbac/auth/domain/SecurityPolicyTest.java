package com.riccon.rbac.auth.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * 安全策略默认值与范围校验领域规则单元测试。
 */
class SecurityPolicyTest {

    @Test
    void defaultsMatchBrAuthBaseline() {
        SecurityPolicy policy = SecurityPolicy.defaults();

        assertThat(policy.passwordMinLength()).isEqualTo(8);
        assertThat(policy.passwordMaxLength()).isEqualTo(20);
        assertThat(policy.passwordRequiredCategories()).isEqualTo(3);
        assertThat(policy.passwordExpireDays()).isEqualTo(90);
        assertThat(policy.sessionIdleMinutes()).isEqualTo(30);
        assertThat(policy.sessionAbsoluteHours()).isEqualTo(8);
        assertThat(policy.captchaExpireMinutes()).isEqualTo(5);
        assertThat(policy.loginFailThreshold()).isEqualTo(5);
        assertThat(policy.loginLockMinutes()).isEqualTo(15);
    }

    @Test
    void applyUpdatesEachPolicyKeyWhenWithinLegalRange() {
        SecurityPolicy policy = SecurityPolicy.defaults()
                .apply(SecurityPolicy.KEY_PASSWORD_MIN_LENGTH, 6)
                .apply(SecurityPolicy.KEY_PASSWORD_MAX_LENGTH, 32)
                .apply(SecurityPolicy.KEY_PASSWORD_REQUIRED_CATEGORIES, 4)
                .apply(SecurityPolicy.KEY_PASSWORD_EXPIRE_DAYS, 1)
                .apply(SecurityPolicy.KEY_SESSION_IDLE_MINUTES, 120)
                .apply(SecurityPolicy.KEY_SESSION_ABSOLUTE_HOURS, 24)
                .apply(SecurityPolicy.KEY_CAPTCHA_EXPIRE_MINUTES, 10)
                .apply(SecurityPolicy.KEY_LOGIN_FAIL_THRESHOLD, 10)
                .apply(SecurityPolicy.KEY_LOGIN_LOCK_MINUTES, 60);

        assertThat(policy).isEqualTo(new SecurityPolicy(6, 32, 4, 1, 120, 24, 10, 10, 60));
    }

    @Test
    void applyIgnoresUnknownKeysAndOutOfRangeValues() {
        SecurityPolicy policy = SecurityPolicy.defaults()
                .apply("unknown_key", 9)
                .apply(SecurityPolicy.KEY_LOGIN_FAIL_THRESHOLD, 2)
                .apply(SecurityPolicy.KEY_LOGIN_FAIL_THRESHOLD, 11)
                .apply(SecurityPolicy.KEY_CAPTCHA_EXPIRE_MINUTES, 0)
                .apply(SecurityPolicy.KEY_CAPTCHA_EXPIRE_MINUTES, 11)
                .apply(null, 5);

        assertThat(policy).isEqualTo(SecurityPolicy.defaults());
    }

    @Test
    void applyAcceptsInclusiveBoundariesAndRejectsEachSideOutOfRange() {
        assertThat(SecurityPolicy.defaults().apply(SecurityPolicy.KEY_PASSWORD_MIN_LENGTH, 6)
                .passwordMinLength()).isEqualTo(6);
        assertThat(SecurityPolicy.defaults().apply(SecurityPolicy.KEY_PASSWORD_MIN_LENGTH, 20)
                .passwordMinLength()).isEqualTo(20);
        assertThat(SecurityPolicy.defaults().apply(SecurityPolicy.KEY_PASSWORD_MIN_LENGTH, 5))
                .isEqualTo(SecurityPolicy.defaults());
        assertThat(SecurityPolicy.defaults().apply(SecurityPolicy.KEY_PASSWORD_MIN_LENGTH, 21))
                .isEqualTo(SecurityPolicy.defaults());

        assertThat(SecurityPolicy.defaults().apply(SecurityPolicy.KEY_PASSWORD_MAX_LENGTH, 8)
                .passwordMaxLength()).isEqualTo(8);
        assertThat(SecurityPolicy.defaults().apply(SecurityPolicy.KEY_PASSWORD_MAX_LENGTH, 32)
                .passwordMaxLength()).isEqualTo(32);
        assertThat(SecurityPolicy.defaults().apply(SecurityPolicy.KEY_PASSWORD_MAX_LENGTH, 7))
                .isEqualTo(SecurityPolicy.defaults());

        assertThat(SecurityPolicy.defaults().apply(SecurityPolicy.KEY_PASSWORD_REQUIRED_CATEGORIES, 2)
                .passwordRequiredCategories()).isEqualTo(2);
        assertThat(SecurityPolicy.defaults().apply(SecurityPolicy.KEY_PASSWORD_REQUIRED_CATEGORIES, 5))
                .isEqualTo(SecurityPolicy.defaults());

        assertThat(SecurityPolicy.defaults().apply(SecurityPolicy.KEY_PASSWORD_EXPIRE_DAYS, 1)
                .passwordExpireDays()).isEqualTo(1);
        assertThat(SecurityPolicy.defaults().apply(SecurityPolicy.KEY_PASSWORD_EXPIRE_DAYS, 365)
                .passwordExpireDays()).isEqualTo(365);
        assertThat(SecurityPolicy.defaults().apply(SecurityPolicy.KEY_PASSWORD_EXPIRE_DAYS, 366))
                .isEqualTo(SecurityPolicy.defaults());

        assertThat(SecurityPolicy.defaults().apply(SecurityPolicy.KEY_SESSION_IDLE_MINUTES, 5)
                .sessionIdleMinutes()).isEqualTo(5);
        assertThat(SecurityPolicy.defaults().apply(SecurityPolicy.KEY_SESSION_IDLE_MINUTES, 120)
                .sessionIdleMinutes()).isEqualTo(120);
        assertThat(SecurityPolicy.defaults().apply(SecurityPolicy.KEY_SESSION_IDLE_MINUTES, 121))
                .isEqualTo(SecurityPolicy.defaults());

        assertThat(SecurityPolicy.defaults().apply(SecurityPolicy.KEY_SESSION_ABSOLUTE_HOURS, 1)
                .sessionAbsoluteHours()).isEqualTo(1);
        assertThat(SecurityPolicy.defaults().apply(SecurityPolicy.KEY_SESSION_ABSOLUTE_HOURS, 24)
                .sessionAbsoluteHours()).isEqualTo(24);
        assertThat(SecurityPolicy.defaults().apply(SecurityPolicy.KEY_SESSION_ABSOLUTE_HOURS, 25))
                .isEqualTo(SecurityPolicy.defaults());

        assertThat(SecurityPolicy.defaults().apply(SecurityPolicy.KEY_CAPTCHA_EXPIRE_MINUTES, 1)
                .captchaExpireMinutes()).isEqualTo(1);
        assertThat(SecurityPolicy.defaults().apply(SecurityPolicy.KEY_CAPTCHA_EXPIRE_MINUTES, 10)
                .captchaExpireMinutes()).isEqualTo(10);

        assertThat(SecurityPolicy.defaults().apply(SecurityPolicy.KEY_LOGIN_FAIL_THRESHOLD, 3)
                .loginFailThreshold()).isEqualTo(3);
        assertThat(SecurityPolicy.defaults().apply(SecurityPolicy.KEY_LOGIN_FAIL_THRESHOLD, 10)
                .loginFailThreshold()).isEqualTo(10);

        assertThat(SecurityPolicy.defaults().apply(SecurityPolicy.KEY_LOGIN_LOCK_MINUTES, 1)
                .loginLockMinutes()).isEqualTo(1);
        assertThat(SecurityPolicy.defaults().apply(SecurityPolicy.KEY_LOGIN_LOCK_MINUTES, 60)
                .loginLockMinutes()).isEqualTo(60);
        assertThat(SecurityPolicy.defaults().apply(SecurityPolicy.KEY_LOGIN_LOCK_MINUTES, 61))
                .isEqualTo(SecurityPolicy.defaults());
    }
}
