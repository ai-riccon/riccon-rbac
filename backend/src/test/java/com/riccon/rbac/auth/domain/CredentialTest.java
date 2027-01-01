package com.riccon.rbac.auth.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

/**
 * 凭证领域对象密码有效期边界单元测试：按“满有效期”判定，达到配置天数即过期。
 */
class CredentialTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2027, 1, 1, 10, 0, 0);

    @Test
    void passwordAtEightyNineDaysIsNotExpired() {
        Credential credential = credentialWithChangedTime(NOW.minusDays(89));

        assertThat(credential.isPasswordExpired(NOW, 90)).isFalse();
    }

    @Test
    void passwordReachingExactlyNinetyDaysIsExpired() {
        Credential credential = credentialWithChangedTime(NOW.minusDays(90));

        assertThat(credential.isPasswordExpired(NOW, 90)).isTrue();
    }

    @Test
    void passwordBeyondNinetyDaysIsExpired() {
        Credential credential = credentialWithChangedTime(NOW.minusDays(91));

        assertThat(credential.isPasswordExpired(NOW, 90)).isTrue();
    }

    @Test
    void passwordExpiryUsesConfiguredExpireDays() {
        Credential credential = credentialWithChangedTime(NOW.minusDays(30));

        assertThat(credential.isPasswordExpired(NOW, 30)).isTrue();
        assertThat(credential.isPasswordExpired(NOW, 31)).isFalse();
    }

    @Test
    void missingChangedTimeIsNeverExpired() {
        Credential credential = credentialWithChangedTime(null);

        assertThat(credential.isPasswordExpired(NOW, 1)).isFalse();
    }

    private Credential credentialWithChangedTime(LocalDateTime changedTime) {
        return new Credential(1L, 10L, "hash", changedTime, 0, null, false, 0);
    }
}
