package com.riccon.rbac.auth.application;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import org.springframework.stereotype.Service;

import com.riccon.rbac.auth.api.CredentialAdminApi;
import com.riccon.rbac.auth.api.PasswordPolicyApi;
import com.riccon.rbac.auth.domain.CredentialAdminRepository;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * IF-AUTH-12/IF-AUTH-13 实现：策略校验、BCrypt 散列、强制改密标记、失败计数清零、版本递增与物理清除。
 */
@Service
public class CredentialAdminService implements CredentialAdminApi {

    private final PasswordPolicyApi passwordPolicyApi;
    private final CredentialAdminRepository repository;
    private final Clock clock;

    public CredentialAdminService(
            PasswordPolicyApi passwordPolicyApi, CredentialAdminRepository repository, Clock clock) {
        this.passwordPolicyApi = passwordPolicyApi;
        this.repository = repository;
        this.clock = clock;
    }

    @Override
    public void createCredential(long userId, String rawPassword) {
        if (userId <= 0L || rawPassword == null) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        passwordPolicyApi.validatePassword(rawPassword);
        String hash = passwordPolicyApi.hashPassword(rawPassword);
        repository.insert(userId, hash, now(), true);
    }

    @Override
    public void resetCredential(long userId, String rawPassword) {
        if (userId <= 0L || rawPassword == null) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        passwordPolicyApi.validatePassword(rawPassword);
        String hash = passwordPolicyApi.hashPassword(rawPassword);
        int updated = repository.resetPassword(userId, hash, now(), true);
        if (updated != 1) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
    }

    @Override
    public void purgeCredential(long userId) {
        if (userId <= 0L) {
            return;
        }
        repository.deleteByUserId(userId);
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.MILLIS);
    }
}
