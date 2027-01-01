package com.riccon.rbac.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.riccon.rbac.auth.api.PasswordPolicyApi;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * IF-AUTH-10 密码复杂度与 BCrypt 散列/匹配能力集成测试：验证当前安全策略实时生效且散列不可逆。
 */
class AuthPasswordPolicyIT extends AbstractAuthPolicyIntegrationTest {

    @Autowired
    private PasswordPolicyApi passwordPolicyApi;

    @Test
    void passwordPolicyApiUsesCurrentSavedPolicyAndBcryptHashMatches() {
        String token = loginWithPermissions("admin", PERMISSION_VIEW, PERMISSION_UPDATE);
        HttpResult saved = putSecurityPolicy(token, policyBody(10, 20, 3, 90, 30, 8, 5, 5, 15, 0),
                "IDEM-POL-PWD-01");
        assertThat(saved.status()).isEqualTo(200);
        assertThat(saved.body().path("code").asInt()).isZero();

        assertThatThrownBy(() -> passwordPolicyApi.validatePassword("Abcd1234"))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getErrorCode()).isEqualTo(ApiErrorCode.AUTH_PASSWORD_TOO_SHORT);
                    assertThat(exception.getMessage()).isEqualTo("密码长度不满足要求");
                });
        assertThatCode(() -> passwordPolicyApi.validatePassword("Abcd123456")).doesNotThrowAnyException();
        assertThatThrownBy(() -> passwordPolicyApi.validatePassword("abcdefghij"))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getErrorCode()).isEqualTo(ApiErrorCode.AUTH_PASSWORD_CATEGORY_INSUFFICIENT);
                    assertThat(exception.getMessage()).isEqualTo("密码字符类别数量不足");
                });
        assertThatThrownBy(() -> passwordPolicyApi.validatePassword("Abcdefghi密"))
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.getErrorCode()).isEqualTo(ApiErrorCode.AUTH_PASSWORD_CATEGORY_INSUFFICIENT));

        String hash = passwordPolicyApi.hashPassword("Abcd123456");
        assertThat(hash)
                .isNotEqualTo("Abcd123456")
                .startsWith("$2")
                .hasSize(60);
        assertThat(passwordPolicyApi.matchesPassword("Abcd123456", hash)).isTrue();
        assertThat(passwordPolicyApi.matchesPassword("Abcd123457", hash)).isFalse();
    }
}
