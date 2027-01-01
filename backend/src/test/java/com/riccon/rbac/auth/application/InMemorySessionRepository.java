package com.riccon.rbac.auth.application;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.riccon.rbac.auth.domain.AuthSession;
import com.riccon.rbac.auth.domain.SessionRepository;

/**
 * 会话仓储纯内存测试替身，支持乐观锁状态迁移、待补偿标记与重建候选配置。
 */
final class InMemorySessionRepository implements SessionRepository {

    private final List<AuthSession> sessions = new ArrayList<>();
    private boolean failOnInsert;
    private boolean failOnUpdateStatus;
    private int lastActiveUpdates;
    private int batchPendingCalls;
    private List<AuthSession> rebuildCandidates = List.of();

    void setFailOnInsert(boolean failOnInsert) {
        this.failOnInsert = failOnInsert;
    }

    void setFailOnUpdateStatus(boolean failOnUpdateStatus) {
        this.failOnUpdateStatus = failOnUpdateStatus;
    }

    int batchPendingCalls() {
        return batchPendingCalls;
    }

    void setRebuildCandidates(List<AuthSession> rebuildCandidates) {
        this.rebuildCandidates = rebuildCandidates;
    }

    List<AuthSession> sessions() {
        return sessions;
    }

    int lastActiveUpdates() {
        return lastActiveUpdates;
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
        if (failOnInsert) {
            throw new IllegalStateException("模拟会话写入失败");
        }
        sessions.add(new AuthSession(
                sessions.size() + 1L, userId, tokenDigest, loginTime, lastActiveTime, sourceIp,
                absoluteExpireTime, sessionStatus, null, 0, 0));
    }

    @Override
    public Optional<AuthSession> findByTokenDigest(String tokenDigest) {
        return sessions.stream()
                .filter(session -> session.tokenDigest().equals(tokenDigest))
                .findFirst();
    }

    @Override
    public void updateLastActive(long id, int version, LocalDateTime lastActiveTime) {
        lastActiveUpdates++;
        for (int index = 0; index < sessions.size(); index++) {
            AuthSession session = sessions.get(index);
            if (session.id() == id) {
                sessions.set(index, new AuthSession(session.id(), session.userId(), session.tokenDigest(),
                        session.loginTime(), lastActiveTime, session.sourceIp(), session.absoluteExpireTime(),
                        session.sessionStatus(), session.invalidTime(), session.redisCleanupPending(),
                        version + 1));
            }
        }
    }

    @Override
    public void markExpired(long id, int version, LocalDateTime invalidTime) {
        for (int index = 0; index < sessions.size(); index++) {
            AuthSession session = sessions.get(index);
            if (session.id() == id) {
                sessions.set(index, new AuthSession(session.id(), session.userId(), session.tokenDigest(),
                        session.loginTime(), session.lastActiveTime(), session.sourceIp(),
                        session.absoluteExpireTime(), 2, invalidTime, session.redisCleanupPending(),
                        version + 1));
            }
        }
    }

    @Override
    public List<AuthSession> findActiveByUserIdForUpdate(long userId) {
        List<AuthSession> result = new ArrayList<>();
        for (AuthSession session : sessions) {
            if (session.userId() == userId && session.sessionStatus() == AuthSession.STATUS_ACTIVE) {
                result.add(session);
            }
        }
        return result;
    }

    @Override
    public int updateStatus(long id, int version, int sessionStatus, LocalDateTime invalidTime) {
        if (failOnUpdateStatus) {
            return 0;
        }
        for (int index = 0; index < sessions.size(); index++) {
            AuthSession session = sessions.get(index);
            if (session.id() == id && session.version() == version
                    && session.sessionStatus() == AuthSession.STATUS_ACTIVE) {
                sessions.set(index, new AuthSession(session.id(), session.userId(), session.tokenDigest(),
                        session.loginTime(), session.lastActiveTime(), session.sourceIp(),
                        session.absoluteExpireTime(), sessionStatus, invalidTime,
                        session.redisCleanupPending(), version + 1));
                return 1;
            }
        }
        return 0;
    }

    @Override
    public void markRedisCleanupPending(long id) {
        updateRedisCleanupPending(id);
    }

    @Override
    public void markRedisCleanupPendingBatch(List<Long> sessionIds) {
        if (sessionIds == null) {
            return;
        }
        batchPendingCalls++;
        for (Long sessionId : sessionIds) {
            if (sessionId != null) {
                updateRedisCleanupPending(sessionId);
            }
        }
    }

    private void updateRedisCleanupPending(long id) {
        for (int index = 0; index < sessions.size(); index++) {
            AuthSession session = sessions.get(index);
            if (session.id() == id) {
                sessions.set(index, new AuthSession(session.id(), session.userId(), session.tokenDigest(),
                        session.loginTime(), session.lastActiveTime(), session.sourceIp(),
                        session.absoluteExpireTime(), session.sessionStatus(), session.invalidTime(),
                        1, session.version() + 1));
            }
        }
    }

    @Override
    public List<AuthSession> findActiveForRebuild(LocalDateTime now, int limit) {
        return rebuildCandidates;
    }
}
