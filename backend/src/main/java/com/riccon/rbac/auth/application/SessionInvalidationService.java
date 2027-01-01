package com.riccon.rbac.auth.application;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.riccon.rbac.auth.api.SessionInvalidationApi;
import com.riccon.rbac.auth.api.SessionInvalidationResult;
import com.riccon.rbac.auth.domain.AuthSession;
import com.riccon.rbac.auth.domain.SessionRepository;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * IF-AUTH-11 实现：在调用方事务内失效会话并登记事务提交后的 Redis 清理。
 */
@Service
public class SessionInvalidationService implements SessionInvalidationApi {

    private final SessionRepository sessionRepository;
    private final SessionCleanupService sessionCleanupService;
    private final Clock clock;

    public SessionInvalidationService(
            SessionRepository sessionRepository,
            SessionCleanupService sessionCleanupService,
            Clock clock) {
        this.sessionRepository = sessionRepository;
        this.sessionCleanupService = sessionCleanupService;
        this.clock = clock;
    }

    @Override
    public SessionInvalidationResult invalidateUserSessions(long userId, String excludeTokenDigest) {
        if (userId <= 0L) {
            return new SessionInvalidationResult(0);
        }
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.MILLIS);
        List<AuthSession> active = sessionRepository.findActiveByUserIdForUpdate(userId);
        List<AuthSession> invalidated = new ArrayList<>();
        for (AuthSession session : active) {
            if (excludeTokenDigest != null && !excludeTokenDigest.isBlank()
                    && excludeTokenDigest.equals(session.tokenDigest())) {
                continue;
            }
            int updated = sessionRepository.updateStatus(
                    session.id(), session.version(), AuthSession.STATUS_INVALIDATED, now);
            if (updated != 1) {
                throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
            }
            invalidated.add(session);
        }
        if (!invalidated.isEmpty()) {
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        sessionCleanupService.cleanupAfterCommit(invalidated);
                    }
                });
            } else {
                sessionCleanupService.cleanupAfterCommit(invalidated);
            }
        }
        return new SessionInvalidationResult(invalidated.size());
    }
}
