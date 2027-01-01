package com.riccon.rbac.auth.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.riccon.rbac.auth.api.SessionInvalidationResult;
import com.riccon.rbac.auth.domain.AuthSession;
import com.riccon.rbac.auth.domain.SessionRepository;

class SessionInvalidationServiceTest {

    @AfterEach
    void cleanSynchronization() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
        TransactionSynchronizationManager.setActualTransactionActive(false);
    }

    @Test
    void invalidatesActiveSessionsExceptExcludedAndRegistersAfterCommitCleanup() {
        SessionRepository repository = mock(SessionRepository.class);
        SessionCleanupService cleanup = mock(SessionCleanupService.class);
        Clock clock = Clock.fixed(Instant.parse("2027-01-01T02:00:00Z"), ZoneId.of("Asia/Shanghai"));
        LocalDateTime now = LocalDateTime.of(2027, 1, 1, 10, 0);
        AuthSession s1 = session(1L, 7L, "digest1", 0);
        AuthSession s2 = session(2L, 7L, "digest2", 3);
        when(repository.findActiveByUserIdForUpdate(7L)).thenReturn(List.of(s1, s2));
        when(repository.updateStatus(1L, 0, AuthSession.STATUS_INVALIDATED, now)).thenReturn(1);
        when(repository.updateStatus(2L, 3, AuthSession.STATUS_INVALIDATED, now)).thenReturn(1);
        TransactionSynchronizationManager.initSynchronization();
        TransactionSynchronizationManager.setActualTransactionActive(true);
        SessionInvalidationService service = new SessionInvalidationService(repository, cleanup, clock);
        SessionInvalidationResult result = service.invalidateUserSessions(7L, "digest2");
        assertThat(result.invalidatedCount()).isEqualTo(1);
        verify(repository).updateStatus(1L, 0, AuthSession.STATUS_INVALIDATED, now);
        verify(repository, never()).updateStatus(2L, 3, AuthSession.STATUS_INVALIDATED, now);
        verify(cleanup, never()).cleanupAfterCommit(org.mockito.ArgumentMatchers.anyList());
        List<TransactionSynchronization> syncs = TransactionSynchronizationManager.getSynchronizations();
        assertThat(syncs).hasSize(1);
        syncs.forEach(TransactionSynchronization::afterCommit);
        verify(cleanup).cleanupAfterCommit(List.of(s1));
    }

    @Test
    void nullExcludeInvalidatesAllActiveSessions() {
        SessionRepository repository = mock(SessionRepository.class);
        SessionCleanupService cleanup = mock(SessionCleanupService.class);
        Clock clock = Clock.fixed(Instant.parse("2027-01-01T02:00:00Z"), ZoneId.of("Asia/Shanghai"));
        LocalDateTime now = LocalDateTime.of(2027, 1, 1, 10, 0);
        AuthSession s1 = session(1L, 7L, "digest1", 0);
        when(repository.findActiveByUserIdForUpdate(7L)).thenReturn(List.of(s1));
        when(repository.updateStatus(1L, 0, AuthSession.STATUS_INVALIDATED, now)).thenReturn(1);
        SessionInvalidationService service = new SessionInvalidationService(repository, cleanup, clock);
        SessionInvalidationResult result = service.invalidateUserSessions(7L, null);
        assertThat(result.invalidatedCount()).isEqualTo(1);
        verify(cleanup).cleanupAfterCommit(List.of(s1));
    }

    private AuthSession session(long id, long userId, String digest, int version) {
        LocalDateTime now = LocalDateTime.of(2027, 1, 1, 9, 0);
        return new AuthSession(id, userId, digest, now, now, "127.0.0.1", now.plusHours(8),
                AuthSession.STATUS_ACTIVE, null, 0, version);
    }
}
