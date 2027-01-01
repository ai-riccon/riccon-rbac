package com.riccon.rbac.auth.infra;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.riccon.rbac.auth.domain.Credential;
import com.riccon.rbac.auth.domain.CredentialRepository;

/**
 * 基于 MyBatis 的凭证仓储实现，负责领域对象与持久化记录的转换。
 */
@Repository
public class AuthCredentialRepositoryImpl implements CredentialRepository {

    private final AuthCredentialMapper authCredentialMapper;

    public AuthCredentialRepositoryImpl(AuthCredentialMapper authCredentialMapper) {
        this.authCredentialMapper = authCredentialMapper;
    }

    @Override
    public Optional<Credential> findByUserId(long userId) {
        AuthCredentialRecord record = authCredentialMapper.selectByUserId(userId);
        if (record == null) {
            return Optional.empty();
        }
        return Optional.of(new Credential(
                record.getId() == null ? 0L : record.getId(),
                record.getUserId() == null ? userId : record.getUserId(),
                record.getPasswordHash(),
                record.getPasswordChangedTime(),
                record.getFailedAttemptCount() == null ? 0 : record.getFailedAttemptCount(),
                record.getLockUntilTime(),
                record.getPasswordChangeRequired() != null && record.getPasswordChangeRequired() == 1,
                record.getVersion() == null ? 0 : record.getVersion()));
    }

    @Override
    public boolean updateFailedCount(long id, int version, int failedAttemptCount) {
        return authCredentialMapper.updateFailedCount(id, version, failedAttemptCount) == 1;
    }

    @Override
    public boolean updateFailedCountAndClearLock(long id, int version, int failedAttemptCount) {
        return authCredentialMapper.updateFailedCountAndClearLock(id, version, failedAttemptCount) == 1;
    }

    @Override
    public boolean updateFailedCountAndLock(
            long id, int version, int failedAttemptCount, LocalDateTime lockUntilTime) {
        return authCredentialMapper.updateFailedCountAndLock(id, version, failedAttemptCount, lockUntilTime) == 1;
    }

    @Override
    public boolean resetFailureState(long id, int version) {
        return authCredentialMapper.resetFailureState(id, version) == 1;
    }

    @Override
    public boolean updatePassword(
            long id, int version, String passwordHash, LocalDateTime changedTime,
            boolean passwordChangeRequired) {
        return authCredentialMapper.updatePassword(
                id, version, passwordHash, changedTime, passwordChangeRequired ? 1 : 0) == 1;
    }
}
