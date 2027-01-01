package com.riccon.rbac.auth.infra;

import java.time.LocalDateTime;

import org.springframework.stereotype.Repository;

import com.riccon.rbac.auth.domain.CredentialAdminRepository;

/**
 * 凭证管理仓储实现：领域接口到 MyBatis Mapper 的转换。
 */
@Repository
public class AuthCredentialAdminRepositoryImpl implements CredentialAdminRepository {

    private final AuthCredentialAdminMapper mapper;

    public AuthCredentialAdminRepositoryImpl(AuthCredentialAdminMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void insert(
            long userId, String passwordHash, LocalDateTime changedTime, boolean passwordChangeRequired) {
        mapper.insert(userId, passwordHash, changedTime, passwordChangeRequired ? 1 : 0);
    }

    @Override
    public int resetPassword(
            long userId, String passwordHash, LocalDateTime changedTime, boolean passwordChangeRequired) {
        return mapper.resetPassword(userId, passwordHash, changedTime, passwordChangeRequired ? 1 : 0);
    }

    @Override
    public int deleteByUserId(long userId) {
        return mapper.deleteByUserId(userId);
    }
}
