package com.riccon.rbac.auth.infra;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.riccon.rbac.auth.domain.AuthSession;
import com.riccon.rbac.auth.domain.SessionRepository;

/**
 * 基于 MyBatis 的会话仓储实现，负责领域对象与持久化记录的转换。
 */
@Repository
public class AuthSessionRepositoryImpl implements SessionRepository {

    private final AuthSessionMapper authSessionMapper;

    public AuthSessionRepositoryImpl(AuthSessionMapper authSessionMapper) {
        this.authSessionMapper = authSessionMapper;
    }

    @Override
    public void insert(
            long userId,
            String tokenDigest,
            LocalDateTime loginTime,
            LocalDateTime lastActiveTime,
            String sourceIp,
            LocalDateTime absoluteExpireTime,
            int sessionStatus) {
        authSessionMapper.insert(
                userId, tokenDigest, loginTime, lastActiveTime, sourceIp, absoluteExpireTime, sessionStatus);
    }

    @Override
    public Optional<AuthSession> findByTokenDigest(String tokenDigest) {
        AuthSessionRecord record = authSessionMapper.selectByTokenDigest(tokenDigest);
        if (record == null) {
            return Optional.empty();
        }
        return Optional.of(new AuthSession(
                record.getId() == null ? 0L : record.getId(),
                record.getUserId() == null ? 0L : record.getUserId(),
                record.getTokenDigest(),
                record.getLoginTime(),
                record.getLastActiveTime(),
                record.getSourceIp(),
                record.getAbsoluteExpireTime(),
                record.getSessionStatus() == null ? 0 : record.getSessionStatus(),
                record.getInvalidTime(),
                record.getRedisCleanupPending() == null ? 0 : record.getRedisCleanupPending(),
                record.getVersion() == null ? 0 : record.getVersion()));
    }

    @Override
    public void updateLastActive(long id, int version, LocalDateTime lastActiveTime) {
        authSessionMapper.updateLastActive(id, version, lastActiveTime);
    }

    @Override
    public void markExpired(long id, int version, LocalDateTime invalidTime) {
        authSessionMapper.markExpired(id, version, invalidTime);
    }

    @Override
    public List<AuthSession> findActiveByUserIdForUpdate(long userId) {
        List<AuthSessionRecord> records = authSessionMapper.selectActiveByUserIdForUpdate(userId);
        List<AuthSession> sessions = new ArrayList<>();
        if (records == null) {
            return sessions;
        }
        for (AuthSessionRecord record : records) {
            sessions.add(toDomain(record));
        }
        return sessions;
    }

    @Override
    public int updateStatus(long id, int version, int sessionStatus, LocalDateTime invalidTime) {
        return authSessionMapper.updateStatus(id, version, sessionStatus, invalidTime);
    }

    @Override
    public void markRedisCleanupPending(long id) {
        authSessionMapper.markRedisCleanupPending(id);
    }

    @Override
    public void markRedisCleanupPendingBatch(List<Long> sessionIds) {
        if (sessionIds == null || sessionIds.isEmpty()) {
            return;
        }
        authSessionMapper.markRedisCleanupPendingBatch(sessionIds);
    }

    @Override
    public List<AuthSession> findActiveForRebuild(LocalDateTime now, int limit) {
        List<AuthSessionRecord> records = authSessionMapper.selectActiveForRebuild(now, limit);
        List<AuthSession> sessions = new ArrayList<>();
        if (records == null) {
            return sessions;
        }
        for (AuthSessionRecord record : records) {
            sessions.add(toDomain(record));
        }
        return sessions;
    }

    private AuthSession toDomain(AuthSessionRecord record) {
        return new AuthSession(
                record.getId() == null ? 0L : record.getId(),
                record.getUserId() == null ? 0L : record.getUserId(),
                record.getTokenDigest(),
                record.getLoginTime(),
                record.getLastActiveTime(),
                record.getSourceIp(),
                record.getAbsoluteExpireTime(),
                record.getSessionStatus() == null ? 0 : record.getSessionStatus(),
                record.getInvalidTime(),
                record.getRedisCleanupPending() == null ? 0 : record.getRedisCleanupPending(),
                record.getVersion() == null ? 0 : record.getVersion());
    }
}
