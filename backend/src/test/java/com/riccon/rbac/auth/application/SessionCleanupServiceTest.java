package com.riccon.rbac.auth.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.riccon.rbac.auth.domain.AuthSession;

/**
 * 会话失效后 Redis 活跃索引清理服务纯内存单元测试。
 */
class SessionCleanupServiceTest {

    private static final String TOKEN_DIGEST =
            "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";

    private InMemoryActiveSessionStore activeSessionStore;
    private InMemorySessionRepository sessionRepository;
    private SessionCleanupService cleanupService;

    @BeforeEach
    void setUp() {
        activeSessionStore = new InMemoryActiveSessionStore();
        sessionRepository = new InMemorySessionRepository();
        cleanupService = new SessionCleanupService(activeSessionStore, sessionRepository);
    }

    @Test
    void cleanupDeletesRedisIndexAfterTransactionCommit() {
        AuthSession session = seedInvalidatedSession();
        activeSessionStore.save(
                TOKEN_DIGEST,
                new com.riccon.rbac.auth.domain.SessionCacheValue(
                        10L, 1L, 1L, "10.0.0.1", 2L),
                60L);

        cleanupService.cleanupAfterCommit(List.of(session));

        assertThat(activeSessionStore.deleteAttempts()).isEqualTo(1);
        assertThat(activeSessionStore.values()).doesNotContainKey(TOKEN_DIGEST);
        assertThat(sessionRepository.sessions().get(0).redisCleanupPending()).isZero();
    }

    @Test
    void cleanupRetriesThreeTimesThenMarksPendingWithoutThrowing() {
        AuthSession session = seedInvalidatedSession();
        activeSessionStore.setFailOnDelete(true);

        cleanupService.cleanupAfterCommit(List.of(session));

        assertThat(activeSessionStore.deleteAttempts()).isEqualTo(3);
        assertThat(sessionRepository.sessions().get(0).redisCleanupPending()).isEqualTo(1);
        assertThat(sessionRepository.batchPendingCalls()).isZero();
    }

    @Test
    void cleanupMultipleSessionsSharesRetryRoundsAndMarksPendingInBatch() {
        AuthSession first = seedInvalidatedSession();
        AuthSession second = seedInvalidatedSession("bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb", 8L);
        activeSessionStore.setFailOnDelete(true);

        cleanupService.cleanupAfterCommit(List.of(first, second));

        assertThat(activeSessionStore.deleteAttempts()).isEqualTo(6);
        assertThat(sessionRepository.batchPendingCalls()).isEqualTo(1);
        assertThat(sessionRepository.sessions()).allSatisfy(session ->
                assertThat(session.redisCleanupPending()).isEqualTo(1));
    }

    private AuthSession seedInvalidatedSession() {
        return seedInvalidatedSession(TOKEN_DIGEST, 7L);
    }

    private AuthSession seedInvalidatedSession(String tokenDigest, long sessionId) {
        AuthSession session = new AuthSession(
                sessionId,
                10L,
                tokenDigest,
                LocalDateTime.of(2027, 1, 1, 10, 0),
                LocalDateTime.of(2027, 1, 1, 10, 0),
                "10.0.0.1",
                LocalDateTime.of(2027, 1, 1, 18, 0),
                AuthSession.STATUS_LOGOUT,
                LocalDateTime.of(2027, 1, 1, 10, 30),
                0,
                1);
        sessionRepository.sessions().add(session);
        return session;
    }
}
