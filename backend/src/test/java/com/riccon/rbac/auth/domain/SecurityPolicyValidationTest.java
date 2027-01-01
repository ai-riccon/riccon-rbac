package com.riccon.rbac.auth.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;

import org.junit.jupiter.api.Test;

/**
 * 安全策略默认值、合法边界、非法参数提示与持久化映射领域规则单元测试。
 */
class SecurityPolicyValidationTest {

    @Test
    void defaultPolicyIsValidAndCoversAllBoundaryValues() {
        assertThatCode(() -> SecurityPolicy.defaults().ensureValid()).doesNotThrowAnyException();

        SecurityPolicy lower = new SecurityPolicy(6, 8, 2, 1, 5, 1, 1, 3, 1);
        SecurityPolicy upper = new SecurityPolicy(20, 32, 4, 365, 120, 24, 10, 10, 60);
        assertThatCode(lower::ensureValid).doesNotThrowAnyException();
        assertThatCode(upper::ensureValid).doesNotThrowAnyException();
    }

    @Test
    void outOfRangeFieldsRejectedWithFieldNameAndSpecificMessage() {
        assertInvalid(new SecurityPolicy(5, 20, 3, 90, 30, 8, 5, 5, 15), "passwordMinLength");
        assertInvalid(new SecurityPolicy(8, 33, 3, 90, 30, 8, 5, 5, 15), "passwordMaxLength");
        assertInvalid(new SecurityPolicy(8, 20, 1, 90, 30, 8, 5, 5, 15), "passwordRequiredCategories");
        assertInvalid(new SecurityPolicy(8, 20, 3, 0, 30, 8, 5, 5, 15), "passwordExpireDays");
        assertInvalid(new SecurityPolicy(8, 20, 3, 90, 4, 8, 5, 5, 15), "sessionIdleMinutes");
        assertInvalid(new SecurityPolicy(8, 20, 3, 90, 30, 25, 5, 5, 15), "sessionAbsoluteHours");
        assertInvalid(new SecurityPolicy(8, 20, 3, 90, 30, 8, 11, 5, 15), "captchaExpireMinutes");
        assertInvalid(new SecurityPolicy(8, 20, 3, 90, 30, 8, 5, 2, 15), "loginFailThreshold");
        assertInvalid(new SecurityPolicy(8, 20, 3, 90, 30, 8, 5, 5, 61), "loginLockMinutes");
    }

    @Test
    void minLengthGreaterThanMaxLengthRejectedWithBothFieldNames() {
        SecurityPolicy invalid = new SecurityPolicy(10, 8, 3, 90, 30, 8, 5, 5, 15);

        assertThatThrownBy(invalid::ensureValid)
                .isInstanceOfSatisfying(SecurityPolicyRuleException.class, exception -> {
                    assertThat(exception.getMessage()).contains("安全策略参数不合法");
                    assertThat(exception.getMessage()).contains("passwordMinLength");
                    assertThat(exception.getMessage()).contains("passwordMaxLength");
                });
    }

    @Test
    void validPolicyMapsToNinePolicyKeysAndAuditSnapshot() {
        SecurityPolicy policy = new SecurityPolicy(10, 24, 3, 60, 20, 4, 3, 4, 10);

        Map<String, Integer> values = policy.toPolicyValues();
        assertThat(values)
                .hasSize(9)
                .containsEntry(SecurityPolicy.KEY_PASSWORD_MIN_LENGTH, 10)
                .containsEntry(SecurityPolicy.KEY_PASSWORD_MAX_LENGTH, 24)
                .containsEntry(SecurityPolicy.KEY_PASSWORD_REQUIRED_CATEGORIES, 3)
                .containsEntry(SecurityPolicy.KEY_PASSWORD_EXPIRE_DAYS, 60)
                .containsEntry(SecurityPolicy.KEY_SESSION_IDLE_MINUTES, 20)
                .containsEntry(SecurityPolicy.KEY_SESSION_ABSOLUTE_HOURS, 4)
                .containsEntry(SecurityPolicy.KEY_CAPTCHA_EXPIRE_MINUTES, 3)
                .containsEntry(SecurityPolicy.KEY_LOGIN_FAIL_THRESHOLD, 4)
                .containsEntry(SecurityPolicy.KEY_LOGIN_LOCK_MINUTES, 10);

        Map<String, Object> before = SecurityPolicy.defaults().toSnapshot(0);
        assertThat(before)
                .containsEntry("passwordMinLength", 8)
                .containsEntry("passwordMaxLength", 20)
                .containsEntry("passwordRequiredCategories", 3)
                .containsEntry("passwordExpireDays", 90)
                .containsEntry("sessionIdleMinutes", 30)
                .containsEntry("sessionAbsoluteHours", 8)
                .containsEntry("captchaExpireMinutes", 5)
                .containsEntry("loginFailThreshold", 5)
                .containsEntry("loginLockMinutes", 15)
                .containsEntry("version", 0);
        assertThat(policy.toSnapshot(1))
                .containsEntry("passwordMinLength", 10)
                .containsEntry("loginFailThreshold", 4)
                .containsEntry("version", 1);
    }

    private void assertInvalid(SecurityPolicy policy, String expectedField) {
        assertThatThrownBy(policy::ensureValid)
                .isInstanceOfSatisfying(SecurityPolicyRuleException.class, exception -> {
                    assertThat(exception.getMessage()).contains("安全策略参数不合法");
                    assertThat(exception.getMessage()).contains(expectedField);
                });
    }
}
