package com.riccon.rbac.auth.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.riccon.rbac.auth.api.PasswordPolicyApi;
import com.riccon.rbac.auth.domain.CredentialAdminRepository;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;

class CredentialAdminServiceTest {

    private PasswordPolicyApi passwordPolicyApi;
    private CredentialAdminRepository repository;
    private CredentialAdminService service;

    @BeforeEach
    void setUp() {
        passwordPolicyApi = mock(PasswordPolicyApi.class);
        repository = mock(CredentialAdminRepository.class);
        Clock clock = Clock.fixed(Instant.parse("2027-01-01T02:00:00Z"), ZoneId.of("Asia/Shanghai"));
        service = new CredentialAdminService(passwordPolicyApi, repository, clock);
    }

    @Test
    void createCredentialValidatesHashesAndPersistsForcedChange() {
        when(passwordPolicyApi.hashPassword("Abcd1234")).thenReturn("$2a$10$hash");
        service.createCredential(11L, "Abcd1234");
        verify(passwordPolicyApi).validatePassword("Abcd1234");
        verify(repository).insert(11L, "$2a$10$hash",
                java.time.LocalDateTime.of(2027, 1, 1, 10, 0), true);
        assertThat(service).isNotNull();
    }

    @Test
    void resetCredentialUpdatesHashAndVersionWithForcedChange() {
        when(passwordPolicyApi.hashPassword("Abcd5678")).thenReturn("$2a$10$new");
        when(repository.resetPassword(11L, "$2a$10$new",
                java.time.LocalDateTime.of(2027, 1, 1, 10, 0), true)).thenReturn(1);
        service.resetCredential(11L, "Abcd5678");
        verify(passwordPolicyApi).validatePassword("Abcd5678");
        verify(repository).resetPassword(11L, "$2a$10$new",
                java.time.LocalDateTime.of(2027, 1, 1, 10, 0), true);
    }

    @Test
    void weakPasswordPropagatesPolicyErrorAndDoesNotWrite() {
        org.mockito.Mockito.doThrow(new BusinessException(ApiErrorCode.AUTH_PASSWORD_CATEGORY_INSUFFICIENT))
                .when(passwordPolicyApi).validatePassword("weak");
        assertThatThrownBy(() -> service.createCredential(11L, "weak"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("密码字符类别数量不足");
        org.mockito.Mockito.verifyNoInteractions(repository);
    }

    @Test
    void purgeCredentialDeletesPhysically() {
        service.purgeCredential(11L);
        verify(repository).deleteByUserId(11L);
    }
}
