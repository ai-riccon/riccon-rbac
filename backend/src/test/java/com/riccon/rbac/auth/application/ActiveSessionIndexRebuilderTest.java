package com.riccon.rbac.auth.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.riccon.rbac.audit.api.AuditWriter;
import com.riccon.rbac.auth.application.AuthTestDoubles.InMemoryActiveSessionStore;
import com.riccon.rbac.auth.application.AuthTestDoubles.InMemorySecurityPolicyRepository;
import com.riccon.rbac.auth.application.AuthTestDoubles.InMemorySessionRepository;
import com.riccon.rbac.auth.domain.AuthSession;
import com.riccon.rbac.auth.domain.TokenDigest;
import com.riccon.rbac.platform.MutableClock;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * Redis 活跃会话索引重建应用服务纯内存单元测试。
 */
class ActiveSessionIndexRebuilderTest {

    private static final Instant BASE_INSTANT = Instant.parse("2027-01-01T02:00:00Z");
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final String TOKEN_DIGEST = TokenDigest.sha256Hex("token");

    private MutableClock clock;
    private InMemoryActiveSessionStore activeSessionStore;
    private InMemorySessionRepository sessionRepository;
    private ActiveSessionIndexRebuilder rebuilder;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(BASE_INSTANT, ZONE);
        activeSessionStore = new InMemoryActiveSessionStore();
        sessionRepository = new InMemorySessionRepository();
        rebuilder = new ActiveSessionIndexRebuilder(
                activeSessionStore,
                sessionRepository,
                new SecurityPolicyProvider(new InMemorySecurityPolicyRepository()),
                clock);
    }

    @Test
    void rebuildsMissingActiveSessionWithConservativeTtl() {
        sessionRepository.setRebuildCandidates(List.of(
                activeSession(now().minusMinutes(5), now().plusHours(7), 1, null)));

        int rebuilt = rebuilder.rebuildMissingActiveSessions();

        assertThat(rebuilt).isEqualTo(1);
        assertThat(activeSessionStore.values()).containsKey(TOKEN_DIGEST);
        assertThat(activeSessionStore.ttls().get(TOKEN_DIGEST)).isEqualTo(1500L);
        assertThat(activeSessionStore.values().get(TOKEN_DIGEST).userId()).isEqualTo(10L);
    }

    @Test
    void skipsExistingIndexAndThrottleMarginExpiredAndInvalidSessions() {
        activeSessionStore.save(
                TOKEN_DIGEST,
                new com.riccon.rbac.auth.domain.SessionCacheValue(
                        10L, toMillis(now().minusMinutes(10)), toMillis(now()), "10.0.0.1", toMillis(now().plusHours(7))),
                600L);
        sessionRepository.setRebuildCandidates(List.of(
                activeSession(now().minusMinutes(5), now().plusHours(7), 1, null)));
        assertThat(rebuilder.rebuildMissingActiveSessions()).isZero();

        activeSessionStore.values().clear();
        activeSessionStore.ttls().clear();
        sessionRepository.setRebuildCandidates(List.of(
                activeSession(now().minusMinutes(29).minusSeconds(30), now().plusHours(7), 1, null),
                activeSession(now().minusMinutes(5), now().minusMinutes(1), 1, null),
                activeSession(now().minusMinutes(5), now().plusHours(7), 2, now().minusMinutes(1)),
                activeSession(now().minusMinutes(5), now().plusHours(7), 1, now().minusMinutes(1))));

        assertThat(rebuilder.rebuildMissingActiveSessions()).isZero();
        assertThat(activeSessionStore.values()).isEmpty();
    }

    @Test
    void redisFailurePropagatesFailClosedException() {
        activeSessionStore.setFailOnFind(true);
        sessionRepository.setRebuildCandidates(List.of(
                activeSession(now().minusMinutes(5), now().plusHours(7), 1, null)));

        assertThatThrownBy(() -> rebuilder.rebuildMissingActiveSessions())
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.getErrorCode().getCode()).isEqualTo(100007));
    }

    private AuthSession activeSession(
            LocalDateTime lastActive, LocalDateTime absoluteExpire, int status, LocalDateTime invalidTime) {
        return new AuthSession(
                1L, 10L, TOKEN_DIGEST, now().minusMinutes(10), lastActive, "10.0.0.1", absoluteExpire,
                status, invalidTime, 0, 0);
    }

    private LocalDateTime now() {
        return LocalDateTime.ofInstant(clock.instant(), ZONE);
    }

    private long toMillis(LocalDateTime time) {
        return time.atZone(ZONE).toInstant().toEpochMilli();
    }
}
