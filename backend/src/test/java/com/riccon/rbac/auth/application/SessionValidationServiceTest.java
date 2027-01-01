package com.riccon.rbac.auth.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.riccon.rbac.auth.application.AuthTestDoubles.InMemoryCredentialRepository;
import com.riccon.rbac.auth.application.AuthTestDoubles.InMemorySecurityPolicyRepository;
import com.riccon.rbac.auth.application.AuthTestDoubles.InMemoryUserQueryApi;
import com.riccon.rbac.auth.domain.AuthSession;
import com.riccon.rbac.auth.domain.Credential;
import com.riccon.rbac.auth.domain.SessionCacheValue;
import com.riccon.rbac.auth.domain.TokenDigest;
import com.riccon.rbac.platform.MutableClock;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * 会话校验应用服务纯内存单元测试。
 */
class SessionValidationServiceTest {

    private static final Instant BASE_INSTANT = Instant.parse("2027-01-01T02:00:00Z");
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final String TOKEN = "session-token";
    private static final String DIGEST = TokenDigest.sha256Hex(TOKEN);

    private MutableClock clock;
    private InMemoryActiveSessionStore activeSessionStore;
    private InMemorySessionRepository sessionRepository;
    private InMemoryUserQueryApi userQueryApi;
    private SessionValidationService service;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(BASE_INSTANT, ZONE);
        activeSessionStore = new InMemoryActiveSessionStore();
        sessionRepository = new InMemorySessionRepository();
        userQueryApi = new InMemoryUserQueryApi();
        userQueryApi.addUser(10L, "zhangsan", "张三", 1);
        service = new SessionValidationService(
                activeSessionStore,
                sessionRepository,
                userQueryApi,
                new InMemoryCredentialRepository(null),
                new SecurityPolicyProvider(new InMemorySecurityPolicyRepository()),
                clock);
    }

    @Test
    void validSessionReturnsAuthContextRefreshesCacheAndUpdatesThrottledLastActive() {
        seedSession(now().minusMinutes(2), now().plusHours(7), 1, null);
        seedCache(now().minusMinutes(2), now().plusHours(7));

        Optional<AuthContext> context = service.validate(TOKEN);

        assertThat(context).isPresent();
        assertThat(context.get().userId()).isEqualTo(10L);
        assertThat(context.get().loginAccount()).isEqualTo("zhangsan");
        assertThat(context.get().tokenDigest()).isEqualTo(DIGEST);
        assertThat(activeSessionStore.values().get(DIGEST).lastActiveTimeMillis())
                .isEqualTo(BASE_INSTANT.toEpochMilli());
        assertThat(activeSessionStore.ttls().get(DIGEST)).isPositive().isLessThanOrEqualTo(1800L);
        assertThat(sessionRepository.lastActiveUpdates()).isEqualTo(1);
    }

    @Test
    void recentLastActiveWithinThrottleWindowDoesNotWriteDatabase() {
        seedSession(now().minusSeconds(30), now().plusHours(7), 1, null);
        seedCache(now().minusSeconds(30), now().plusHours(7));

        assertThat(service.validate(TOKEN)).isPresent();
        assertThat(sessionRepository.lastActiveUpdates()).isZero();
    }

    @Test
    void redisMissReturnsEmptyWithoutQueryingDatabase() {
        seedSession(now().minusMinutes(1), now().plusHours(7), 1, null);

        assertThat(service.validate(TOKEN)).isEmpty();
        assertThat(sessionRepository.sessions()).hasSize(1);
        assertThat(userQueryApi.findAccessCalls()).isZero();
    }

    @Test
    void absentOrInvalidDatabaseSessionReturnsEmpty() {
        seedCache(now().minusMinutes(1), now().plusHours(7));
        assertThat(service.validate(TOKEN)).isEmpty();

        setUp();
        seedSession(now().minusMinutes(1), now().plusHours(7), 2, now().minusMinutes(1));
        seedCache(now().minusMinutes(1), now().plusHours(7));
        assertThat(service.validate(TOKEN)).isEmpty();
    }

    @Test
    void absoluteExpireInDbOrCacheReturnsEmpty() {
        seedSession(now().minusMinutes(1), now().minusSeconds(1), 1, null);
        seedCache(now().minusMinutes(1), now().plusHours(7));
        assertThat(service.validate(TOKEN)).isEmpty();

        setUp();
        seedSession(now().minusMinutes(1), now().plusHours(7), 1, null);
        seedCache(now().minusMinutes(1), now().minusSeconds(1));
        assertThat(service.validate(TOKEN)).isEmpty();
    }

    @Test
    void expiredIdleWindowReturnsEmpty() {
        seedSession(now().minusMinutes(31), now().plusHours(7), 1, null);
        seedCache(now().minusMinutes(31), now().plusHours(7));

        assertThat(service.validate(TOKEN)).isEmpty();
    }

    @Test
    void disabledOrDeletedUserReturnsEmpty() {
        userQueryApi = new InMemoryUserQueryApi();
        userQueryApi.addUser(10L, "zhangsan", "张三", 2);
        service = new SessionValidationService(
                activeSessionStore,
                sessionRepository,
                userQueryApi,
                new InMemoryCredentialRepository(null),
                new SecurityPolicyProvider(new InMemorySecurityPolicyRepository()),
                clock);
        seedSession(now().minusMinutes(1), now().plusHours(7), 1, null);
        seedCache(now().minusMinutes(1), now().plusHours(7));

        assertThat(service.validate("unknown-user-token")).isEmpty();
        assertThat(service.validate(TOKEN)).isEmpty();
    }

    @Test
    void redisUnavailablePropagatesFailClosedBusinessException() {
        activeSessionStore.setFailOnFind(true);

        assertThatThrownBy(() -> service.validate(TOKEN))
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.getErrorCode().getCode()).isEqualTo(100007));
    }

    @Test
    void blankOrNullTokenReturnsEmptyWithoutRedisAccess() {
        assertThat(service.validate(null)).isEmpty();
        assertThat(service.validate(" ")).isEmpty();
    }

    @Test
    void idleExpiredCacheHitMarksDatabaseSessionExpiredAndRemovesIndex() {
        seedSession(now().minusMinutes(31), now().plusHours(7), 1, null);
        seedCache(now().minusMinutes(31), now().plusHours(7));

        assertThat(service.validate(TOKEN)).isEmpty();

        AuthSession session = sessionRepository.sessions().get(0);
        assertThat(session.sessionStatus()).isEqualTo(2);
        assertThat(session.invalidTime()).isEqualTo(now());
        assertThat(activeSessionStore.values()).doesNotContainKey(DIGEST);
    }

    @Test
    void absoluteExpiredCacheHitMarksDatabaseSessionExpired() {
        seedSession(now().minusMinutes(1), now().minusSeconds(1), 1, null);
        seedCache(now().minusMinutes(1), now().minusSeconds(1));

        assertThat(service.validate(TOKEN)).isEmpty();

        AuthSession session = sessionRepository.sessions().get(0);
        assertThat(session.sessionStatus()).isEqualTo(2);
        assertThat(session.invalidTime()).isEqualTo(now());
    }

    @Test
    void redisMissWithIdleExpiredDatabaseSessionMarksExpiredWithoutAllowingAccess() {
        seedSession(now().minusMinutes(31), now().plusHours(7), 1, null);

        assertThat(service.validate(TOKEN)).isEmpty();

        AuthSession session = sessionRepository.sessions().get(0);
        assertThat(session.sessionStatus()).isEqualTo(2);
        assertThat(session.invalidTime()).isEqualTo(now());
        assertThat(userQueryApi.findAccessCalls()).isZero();
    }

    @Test
    void passwordFlagsArePopulatedFromCredentialAndPolicy() {
        Credential credential = new Credential(
                1L, 10L, "hash", now().minusDays(91), 0, null, true, 0);
        service = new SessionValidationService(
                activeSessionStore,
                sessionRepository,
                userQueryApi,
                new InMemoryCredentialRepository(credential),
                new SecurityPolicyProvider(new InMemorySecurityPolicyRepository()),
                clock);
        seedSession(now().minusMinutes(1), now().plusHours(7), 1, null);
        seedCache(now().minusMinutes(1), now().plusHours(7));

        AuthContext context = service.validate(TOKEN).orElseThrow();

        assertThat(context.passwordChangeRequired()).isTrue();
        assertThat(context.passwordExpired()).isTrue();
    }

    @Test
    void passwordExpiredFlagTrueWhenReachingExactlyNinetyDays() {
        Credential credential = new Credential(
                1L, 10L, "hash", now().minusDays(90), 0, null, false, 0);
        service = new SessionValidationService(
                activeSessionStore,
                sessionRepository,
                userQueryApi,
                new InMemoryCredentialRepository(credential),
                new SecurityPolicyProvider(new InMemorySecurityPolicyRepository()),
                clock);
        seedSession(now().minusMinutes(1), now().plusHours(7), 1, null);
        seedCache(now().minusMinutes(1), now().plusHours(7));

        AuthContext context = service.validate(TOKEN).orElseThrow();

        assertThat(context.passwordExpired()).isTrue();
        assertThat(context.passwordChangeRequired()).isFalse();
    }

    @Test
    void passwordExpiredFlagFalseAtEightyNineDays() {
        Credential credential = new Credential(
                1L, 10L, "hash", now().minusDays(89), 0, null, false, 0);
        service = new SessionValidationService(
                activeSessionStore,
                sessionRepository,
                userQueryApi,
                new InMemoryCredentialRepository(credential),
                new SecurityPolicyProvider(new InMemorySecurityPolicyRepository()),
                clock);
        seedSession(now().minusMinutes(1), now().plusHours(7), 1, null);
        seedCache(now().minusMinutes(1), now().plusHours(7));

        AuthContext context = service.validate(TOKEN).orElseThrow();

        assertThat(context.passwordExpired()).isFalse();
    }

    private void seedSession(
            LocalDateTime lastActive, LocalDateTime absoluteExpire, int status, LocalDateTime invalidTime) {
        sessionRepository.sessions().add(new AuthSession(
                1L, 10L, DIGEST, now().minusMinutes(10), lastActive, "10.0.0.1", absoluteExpire,
                status, invalidTime, 0, 0));
    }

    private void seedCache(LocalDateTime lastActive, LocalDateTime absoluteExpire) {
        activeSessionStore.save(
                DIGEST,
                new SessionCacheValue(
                        10L,
                        toMillis(now().minusMinutes(10)),
                        toMillis(lastActive),
                        "10.0.0.1",
                        toMillis(absoluteExpire)),
                1800L);
    }

    private LocalDateTime now() {
        return LocalDateTime.ofInstant(clock.instant(), ZONE);
    }

    private long toMillis(LocalDateTime time) {
        return time.atZone(ZONE).toInstant().toEpochMilli();
    }
}
