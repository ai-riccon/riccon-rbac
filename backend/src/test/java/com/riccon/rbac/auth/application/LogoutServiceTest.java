package com.riccon.rbac.auth.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.riccon.rbac.audit.api.AuditConstants;
import com.riccon.rbac.auth.application.AuthTestDoubles.CapturingAuditWriter;
import com.riccon.rbac.auth.application.AuthTestDoubles.NoOpTransactionManager;
import com.riccon.rbac.auth.domain.AuthSession;
import com.riccon.rbac.auth.domain.SessionCacheValue;
import com.riccon.rbac.platform.MutableClock;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * 退出登录应用服务纯内存单元测试。
 */
class LogoutServiceTest {

    private static final Instant BASE_INSTANT = Instant.parse("2027-01-01T02:00:00Z");
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final String TOKEN = "logout-session-token";
    private static final String DIGEST = com.riccon.rbac.auth.domain.TokenDigest.sha256Hex(TOKEN);

    private MutableClock clock;
    private InMemorySessionRepository sessionRepository;
    private InMemoryActiveSessionStore activeSessionStore;
    private CapturingAuditWriter auditWriter;
    private LogoutService logoutService;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(BASE_INSTANT, ZONE);
        sessionRepository = new InMemorySessionRepository();
        activeSessionStore = new InMemoryActiveSessionStore();
        auditWriter = new CapturingAuditWriter();
        logoutService = new LogoutService(
                sessionRepository,
                auditWriter,
                new SessionCleanupService(activeSessionStore, sessionRepository),
                clock,
                new NoOpTransactionManager());
        LocalDateTime now = LocalDateTime.ofInstant(clock.instant(), ZONE);
        sessionRepository.insert(
                10L, DIGEST, now.minusMinutes(5), now.minusMinutes(1), "10.0.0.1", now.plusHours(7),
                AuthSession.STATUS_ACTIVE);
        activeSessionStore.save(
                DIGEST, new SessionCacheValue(10L, 1L, 1L, "10.0.0.1", 2L), 1800L);
    }

    @Test
    void logoutUpdatesSessionWritesLogoutLogAndDeletesRedisIndex() {
        logoutService.logout(context(), "10.0.0.9");

        AuthSession session = sessionRepository.sessions().get(0);
        assertThat(session.sessionStatus()).isEqualTo(AuthSession.STATUS_LOGOUT);
        assertThat(session.invalidTime()).isNotNull();
        assertThat(session.redisCleanupPending()).isZero();
        assertThat(auditWriter.loginLogs()).hasSize(1);
        assertThat(auditWriter.loginLogs().get(0).eventType()).isEqualTo(AuditConstants.LOGIN_EVENT_LOGOUT);
        assertThat(auditWriter.loginLogs().get(0).resultStatus()).isEqualTo(AuditConstants.RESULT_SUCCESS);
        assertThat(auditWriter.loginLogs().get(0).loginAccount()).isEqualTo("zhangsan");
        assertThat(auditWriter.loginLogs().get(0).sourceIp()).isEqualTo("10.0.0.9");
        assertThat(activeSessionStore.values()).doesNotContainKey(DIGEST);
    }

    @Test
    void logoutRedisCleanupFailureKeepsCommittedStatusAndMarksPending() {
        activeSessionStore.setFailOnDelete(true);

        logoutService.logout(context(), "10.0.0.9");

        AuthSession session = sessionRepository.sessions().get(0);
        assertThat(session.sessionStatus()).isEqualTo(AuthSession.STATUS_LOGOUT);
        assertThat(session.redisCleanupPending()).isEqualTo(1);
        assertThat(activeSessionStore.deleteAttempts()).isEqualTo(3);
        assertThat(auditWriter.loginLogs()).hasSize(1);
    }

    @Test
    void logoutWithInactiveSessionReturns100002WithoutLog() {
        sessionRepository.sessions().clear();
        sessionRepository.insert(
                10L, DIGEST, LocalDateTime.ofInstant(clock.instant(), ZONE),
                LocalDateTime.ofInstant(clock.instant(), ZONE), "10.0.0.1",
                LocalDateTime.ofInstant(clock.instant().plus(Duration.ofHours(1)), ZONE),
                AuthSession.STATUS_LOGOUT);

        assertThatThrownBy(() -> logoutService.logout(context(), "10.0.0.9"))
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.getErrorCode()).isEqualTo(ApiErrorCode.COMMON_UNAUTHORIZED));
        assertThat(auditWriter.loginLogs()).isEmpty();
    }

    private AuthContext context() {
        return new AuthContext(10L, "zhangsan", "张三", 1L, DIGEST, false, false);
    }
}
