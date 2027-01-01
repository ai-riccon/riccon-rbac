package com.riccon.rbac.auth.application;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.riccon.rbac.auth.application.AuthTestDoubles.InMemorySecurityPolicyRepository;
import com.riccon.rbac.auth.domain.SecurityPolicy;

/**
 * 安全策略读取服务单元测试：默认值回退、非法值忽略、版本读取与每次读取数据库无缓存。
 */
class SecurityPolicyProviderTest {

    @Test
    void emptyRepositoryReturnsDefaultsWithVersionZero() {
        SecurityPolicyProvider provider = new SecurityPolicyProvider(new InMemorySecurityPolicyRepository());

        assertThat(provider.currentPolicy()).isEqualTo(SecurityPolicy.defaults());
        assertThat(provider.currentPolicyView())
                .extracting("passwordMinLength", "passwordMaxLength", "version")
                .containsExactly(8, 20, 0);
    }

    @Test
    void storedValuesOverrideDefaultsAndVersionIsReported() {
        InMemorySecurityPolicyRepository repository = new InMemorySecurityPolicyRepository();
        repository.put(SecurityPolicy.KEY_PASSWORD_MIN_LENGTH, 10);
        repository.put(SecurityPolicy.KEY_LOGIN_FAIL_THRESHOLD, 4);
        repository.put(SecurityPolicy.KEY_SESSION_IDLE_MINUTES, 20);
        repository.setVersion(3);
        SecurityPolicyProvider provider = new SecurityPolicyProvider(repository);

        SecurityPolicy policy = provider.currentPolicy();
        assertThat(policy.passwordMinLength()).isEqualTo(10);
        assertThat(policy.passwordMaxLength()).isEqualTo(20);
        assertThat(policy.loginFailThreshold()).isEqualTo(4);
        assertThat(policy.sessionIdleMinutes()).isEqualTo(20);
        assertThat(provider.currentPolicyView().version()).isEqualTo(3);
    }

    @Test
    void invalidStoredValuesAreIgnoredAndFreshValuesReadOnEveryCall() {
        InMemorySecurityPolicyRepository repository = new InMemorySecurityPolicyRepository();
        repository.put(SecurityPolicy.KEY_PASSWORD_MIN_LENGTH, 21);
        repository.put("unknown_key", 9);
        SecurityPolicyProvider provider = new SecurityPolicyProvider(repository);
        assertThat(provider.currentPolicy().passwordMinLength()).isEqualTo(8);

        repository.put(SecurityPolicy.KEY_PASSWORD_MIN_LENGTH, 12);
        assertThat(provider.currentPolicy().passwordMinLength()).isEqualTo(12);
    }
}
