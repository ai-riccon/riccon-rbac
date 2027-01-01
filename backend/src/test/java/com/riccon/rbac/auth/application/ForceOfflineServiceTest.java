package com.riccon.rbac.auth.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;
import java.util.function.Supplier;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.riccon.rbac.audit.api.AuditConstants;
import com.riccon.rbac.auth.application.AuthTestDoubles.CapturingAuditWriter;
import com.riccon.rbac.auth.application.AuthTestDoubles.InMemoryUserQueryApi;
import com.riccon.rbac.auth.domain.AuthSession;
import com.riccon.rbac.auth.domain.SessionCacheValue;
import com.riccon.rbac.auth.domain.TokenDigest;
import com.riccon.rbac.platform.MutableClock;
import com.riccon.rbac.platform.application.IdempotencyResult;
import com.riccon.rbac.platform.application.IdempotencyService;

/**
 * 按用户强制下线应用服务纯内存单元测试：验证事务编排、双日志与提交后 Redis 清理。
 */
class ForceOfflineServiceTest {

    private static final Instant BASE_INSTANT = Instant.parse("2027-01-01T02:00:00Z");
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private MutableClock clock;
    private InMemoryUserQueryApi userQueryApi;
    private InMemorySessionRepository sessionRepository;
    private InMemoryActiveSessionStore activeSessionStore;
    private CapturingAuditWriter auditWriter;
    private IdempotencyService idempotencyService;
    private ForceOfflineService service;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(BASE_INSTANT, ZONE);
        userQueryApi = new InMemoryUserQueryApi();
        userQueryApi.addUser(10L, "zhangsan", "张三", 1);
        sessionRepository = new InMemorySessionRepository();
        activeSessionStore = new InMemoryActiveSessionStore();
        auditWriter = new CapturingAuditWriter();
        idempotencyService = mock(IdempotencyService.class);
        when(idempotencyService.execute(
                        anyString(), anyString(), anyLong(), any(), eq(ForceOfflineView.class), any()))
                .thenAnswer(invocation -> {
                    Supplier<ForceOfflineView> action = invocation.getArgument(5);
                    return new IdempotencyResult<>(action.get(), false);
                });
        service = new ForceOfflineService(
                userQueryApi,
                sessionRepository,
                auditWriter,
                new SessionCleanupService(activeSessionStore, sessionRepository),
                idempotencyService,
                clock);
    }

    @Test
    void forceOfflineInvalidatesAllActiveSessionsWritesBothLogsAndCleansRedis() {
        LocalDateTime now = LocalDateTime.ofInstant(clock.instant(), ZONE);
        String digest1 = TokenDigest.sha256Hex("token-1");
        String digest2 = TokenDigest.sha256Hex("token-2");
        sessionRepository.insert(10L, digest1, now, now, "10.0.0.1", now.plusHours(8), AuthSession.STATUS_ACTIVE);
        sessionRepository.insert(10L, digest2, now, now, "10.0.0.2", now.plusHours(8), AuthSession.STATUS_ACTIVE);
        activeSessionStore.save(digest1, new SessionCacheValue(10L, 1L, 1L, "10.0.0.1", 2L), 60L);
        activeSessionStore.save(digest2, new SessionCacheValue(10L, 1L, 1L, "10.0.0.2", 2L), 60L);

        IdempotencyResult<ForceOfflineView> result =
                service.forceOffline(99L, "admin", "10", "IDEM-KEY-001", "10.0.0.9");

        assertThat(result.replay()).isFalse();
        assertThat(result.data().userId()).isEqualTo("10");
        assertThat(result.data().invalidatedSessionCount()).isEqualTo(2);
        assertThat(sessionRepository.sessions()).allSatisfy(session -> {
            assertThat(session.sessionStatus()).isEqualTo(AuthSession.STATUS_FORCED_OFFLINE);
            assertThat(session.invalidTime()).isNotNull();
        });
        assertThat(activeSessionStore.values()).isEmpty();
        assertThat(auditWriter.loginLogs()).hasSize(1);
        assertThat(auditWriter.loginLogs().get(0).eventType())
                .isEqualTo(AuditConstants.LOGIN_EVENT_FORCE_LOGOUT);
        assertThat(auditWriter.loginLogs().get(0).operatorId()).isEqualTo(99L);
        assertThat(auditWriter.loginLogs().get(0).operatorAccount()).isEqualTo("admin");
        assertThat(auditWriter.operationLogs()).hasSize(1);
        assertThat(auditWriter.operationLogs().get(0).operationType())
                .isEqualTo(AuditConstants.OPERATION_FORCE_LOGOUT);
        assertThat(auditWriter.operationLogs().get(0).targetId()).isEqualTo("10");
    }

    @Test
    void forceOfflineUnknownOrOfflineTargetReturns100004WithoutLogs() {
        org.assertj.core.api.Assertions.assertThatThrownBy(
                        () -> service.forceOffline(99L, "admin", "10", "IDEM-KEY-002", "10.0.0.9"))
                .isInstanceOfSatisfying(com.riccon.rbac.platform.domain.BusinessException.class, exception ->
                        assertThat(exception.getErrorCode().getCode()).isEqualTo(100004));
        assertThat(auditWriter.loginLogs()).isEmpty();
        assertThat(auditWriter.operationLogs()).isEmpty();
    }

    @Test
    void replaySkipsActionAndRedisCleanup() {
        when(idempotencyService.execute(
                        anyString(), anyString(), anyLong(), any(), eq(ForceOfflineView.class), any()))
                .thenReturn(new IdempotencyResult<>(new ForceOfflineView("10", 2), true));

        IdempotencyResult<ForceOfflineView> result =
                service.forceOffline(99L, "admin", "10", "IDEM-KEY-003", "10.0.0.9");

        assertThat(result.replay()).isTrue();
        assertThat(result.data().invalidatedSessionCount()).isEqualTo(2);
        assertThat(activeSessionStore.deleteAttempts()).isZero();
    }

    @Test
    void invalidTargetUserIdReturns100001WithoutCallingIdempotencyOrLogs() {
        for (String invalidUserId : new String[] {null, " ", "abc", "1".repeat(65)}) {
            org.assertj.core.api.Assertions.assertThatThrownBy(
                            () -> service.forceOffline(99L, "admin", invalidUserId, "IDEM-KEY-005", "10.0.0.9"))
                    .isInstanceOfSatisfying(com.riccon.rbac.platform.domain.BusinessException.class, exception ->
                            assertThat(exception.getErrorCode().getCode()).isEqualTo(100001));
        }
        assertThat(auditWriter.loginLogs()).isEmpty();
        assertThat(auditWriter.operationLogs()).isEmpty();
    }

    @Test
    void concurrentStatusConflictReturns100005WithoutLogsOrCleanup() {
        LocalDateTime now = LocalDateTime.ofInstant(clock.instant(), ZONE);
        String digest = TokenDigest.sha256Hex("conflict-token");
        sessionRepository.insert(10L, digest, now, now, "10.0.0.1", now.plusHours(8), AuthSession.STATUS_ACTIVE);
        sessionRepository.setFailOnUpdateStatus(true);

        org.assertj.core.api.Assertions.assertThatThrownBy(
                        () -> service.forceOffline(99L, "admin", "10", "IDEM-KEY-006", "10.0.0.9"))
                .isInstanceOfSatisfying(com.riccon.rbac.platform.domain.BusinessException.class, exception ->
                        assertThat(exception.getErrorCode().getCode()).isEqualTo(100005));
        assertThat(auditWriter.loginLogs()).isEmpty();
        assertThat(auditWriter.operationLogs()).isEmpty();
        assertThat(activeSessionStore.deleteAttempts()).isZero();
    }

    @Test
    void payloadPassedToIdempotencyContainsOnlyUserIdWhitelist() {
        LocalDateTime now = LocalDateTime.ofInstant(clock.instant(), ZONE);
        String digest = TokenDigest.sha256Hex("whitelist-token");
        sessionRepository.insert(10L, digest, now, now, "10.0.0.1", now.plusHours(8), AuthSession.STATUS_ACTIVE);

        service.forceOffline(99L, "admin", "10", "IDEM-KEY-004", "10.0.0.9");

        ArgumentCaptor<Object> payloadCaptor = ArgumentCaptor.forClass(Object.class);
        verify(idempotencyService).execute(
                eq("IF-AUTH-05"),
                eq("IDEM-KEY-004"),
                eq(99L),
                payloadCaptor.capture(),
                eq(ForceOfflineView.class),
                any());
        assertThat(payloadCaptor.getValue()).isEqualTo(Map.of("userId", "10"));
    }
}
