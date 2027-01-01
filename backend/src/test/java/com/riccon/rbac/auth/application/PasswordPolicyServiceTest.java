package com.riccon.rbac.auth.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.riccon.rbac.auth.application.AuthTestDoubles.InMemorySecurityPolicyRepository;
import com.riccon.rbac.auth.domain.PasswordHasher;
import com.riccon.rbac.auth.domain.PasswordVerifier;
import com.riccon.rbac.auth.domain.SecurityPolicy;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * IF-AUTH-10 密码复杂度校验与散列/匹配能力纯内存单元测试。
 */
class PasswordPolicyServiceTest {

    private InMemorySecurityPolicyRepository policyRepository;
    private PasswordPolicyService service;

    @BeforeEach
    void setUp() {
        policyRepository = new InMemorySecurityPolicyRepository();
        SecurityPolicyProvider provider = new SecurityPolicyProvider(policyRepository);
        PasswordHasher hasher = rawPassword -> "HASH:" + rawPassword;
        PasswordVerifier verifier = (rawPassword, passwordHash) -> passwordHash.equals("HASH:" + rawPassword);
        service = new PasswordPolicyService(provider, hasher, verifier);
    }

    @Test
    void defaultPolicyAcceptsValidLengthAndRequiredThreeCategories() {
        assertThatCode(() -> service.validatePassword("Abcd1234")).doesNotThrowAnyException();
        assertThatCode(() -> service.validatePassword("Abcdefg!" + "123456789012")).doesNotThrowAnyException();
    }

    @Test
    void tooShortPasswordRejectedWith110008AndDefaultMessage() {
        assertThatThrownBy(() -> service.validatePassword("Abc123"))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getErrorCode()).isEqualTo(ApiErrorCode.AUTH_PASSWORD_TOO_SHORT);
                    assertThat(exception.getMessage()).isEqualTo("密码长度不满足要求");
                });
    }

    @Test
    void tooLongPasswordRejectedWith110009AndDefaultMessage() {
        assertThatThrownBy(() -> service.validatePassword("Abcd12345678901234567X"))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getErrorCode()).isEqualTo(ApiErrorCode.AUTH_PASSWORD_TOO_LONG);
                    assertThat(exception.getMessage()).isEqualTo("密码长度超出上限");
                });
    }

    @Test
    void insufficientCategoriesRejectedWith110010AndDefaultMessage() {
        assertThatThrownBy(() -> service.validatePassword("abcdefgh"))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getErrorCode()).isEqualTo(ApiErrorCode.AUTH_PASSWORD_CATEGORY_INSUFFICIENT);
                    assertThat(exception.getMessage()).isEqualTo("密码字符类别数量不足");
                });
        assertThatThrownBy(() -> service.validatePassword("Abcdefg "))
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.getErrorCode()).isEqualTo(ApiErrorCode.AUTH_PASSWORD_CATEGORY_INSUFFICIENT));
    }

    @Test
    void specialCharactersExcludeLettersDigitsAndWhitespace() {
        assertThatCode(() -> service.validatePassword("Abcdefg_")).doesNotThrowAnyException();
        assertThatCode(() -> service.validatePassword("Abcdefg!")).doesNotThrowAnyException();
        assertThatCode(() -> service.validatePassword("Abcdefg$")).doesNotThrowAnyException();
        assertThatThrownBy(() -> service.validatePassword("Abcdefg密"))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getErrorCode()).isEqualTo(ApiErrorCode.AUTH_PASSWORD_CATEGORY_INSUFFICIENT);
                    assertThat(exception.getMessage()).isEqualTo("密码字符类别数量不足");
                });
        assertThatThrownBy(() -> service.validatePassword("Abcdefg\u00A0"))
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.getErrorCode()).isEqualTo(ApiErrorCode.AUTH_PASSWORD_CATEGORY_INSUFFICIENT));
        assertThatThrownBy(() -> service.validatePassword("密码密码密码密码"))
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.getErrorCode()).isEqualTo(ApiErrorCode.AUTH_PASSWORD_CATEGORY_INSUFFICIENT));
        assertThatThrownBy(() -> service.validatePassword("Abcdefg\u200B"))
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.getErrorCode()).isEqualTo(ApiErrorCode.AUTH_PASSWORD_CATEGORY_INSUFFICIENT));
    }

    @Test
    void unicodeDecimalDigitsCountAsDigitCategory() {
        assertThatCode(() -> service.validatePassword("Abcdefg\uFF11")).doesNotThrowAnyException();
    }

    @Test
    void policyUpdatesTakeEffectImmediatelyWithoutCaching() {
        policyRepository.put(SecurityPolicy.KEY_PASSWORD_MIN_LENGTH, 10);
        assertThatThrownBy(() -> service.validatePassword("Abcd1234"))
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.getErrorCode()).isEqualTo(ApiErrorCode.AUTH_PASSWORD_TOO_SHORT));
        assertThatCode(() -> service.validatePassword("Abcd123456")).doesNotThrowAnyException();

        policyRepository.put(SecurityPolicy.KEY_PASSWORD_REQUIRED_CATEGORIES, 4);
        assertThatThrownBy(() -> service.validatePassword("Abcd123456"))
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.getErrorCode()).isEqualTo(ApiErrorCode.AUTH_PASSWORD_CATEGORY_INSUFFICIENT));

        policyRepository.put(SecurityPolicy.KEY_PASSWORD_MIN_LENGTH, 6);
        policyRepository.put(SecurityPolicy.KEY_PASSWORD_MAX_LENGTH, 8);
        policyRepository.put(SecurityPolicy.KEY_PASSWORD_REQUIRED_CATEGORIES, 2);
        assertThatCode(() -> service.validatePassword("abcdefg1")).doesNotThrowAnyException();
        assertThatThrownBy(() -> service.validatePassword("abcdefgh"))
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.getErrorCode()).isEqualTo(ApiErrorCode.AUTH_PASSWORD_CATEGORY_INSUFFICIENT));
    }

    @Test
    void hashAndMatchDelegateToBcryptGateways() {
        String hash = service.hashPassword("Abcd1234");

        assertThat(hash).isEqualTo("HASH:Abcd1234");
        assertThat(service.matchesPassword("Abcd1234", hash)).isTrue();
        assertThat(service.matchesPassword("Wrong1234", hash)).isFalse();
        assertThat(service.matchesPassword(null, hash)).isFalse();
        assertThat(service.matchesPassword("Abcd1234", null)).isFalse();
    }

    @Test
    void hashRejectsNullPlainPasswordWith100001() {
        assertThatThrownBy(() -> service.hashPassword(null))
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.getErrorCode()).isEqualTo(ApiErrorCode.COMMON_INVALID_PARAM));
    }
}
