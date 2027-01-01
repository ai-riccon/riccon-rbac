package com.riccon.rbac.auth.application;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.riccon.rbac.auth.domain.ActiveSessionStore;
import com.riccon.rbac.auth.domain.AuthSession;
import com.riccon.rbac.auth.domain.SessionRepository;

/**
 * 会话失效提交后的 Redis 活跃索引清理：按共享重试轮次与总截止时间（不超过 10 秒）批量清理，
 * 3 轮指数退避后仍未删除的会话统一记录 ERROR/P1 告警并标记待补偿。
 */
@Service
public class SessionCleanupService {

    private static final Logger LOGGER = LoggerFactory.getLogger(SessionCleanupService.class);
    private static final int MAX_ROUNDS = 3;
    private static final long BASE_BACKOFF_MILLIS = 100L;
    private static final long MAX_RETRY_WINDOW_MILLIS = 10_000L;
    private static final long REDIS_CALL_TIMEOUT_BUDGET_MILLIS = 2_000L;

    private final ActiveSessionStore activeSessionStore;
    private final SessionRepository sessionRepository;

    public SessionCleanupService(ActiveSessionStore activeSessionStore, SessionRepository sessionRepository) {
        this.activeSessionStore = activeSessionStore;
        this.sessionRepository = sessionRepository;
    }

    /**
     * 在 MySQL 事务提交后清理失效会话的 Redis 活跃索引；失败不抛出，转为批量待补偿标记。
     */
    public void cleanupAfterCommit(List<AuthSession> invalidatedSessions) {
        if (invalidatedSessions == null || invalidatedSessions.isEmpty()) {
            return;
        }
        long deadlineNanos = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(
                Math.max(0L, MAX_RETRY_WINDOW_MILLIS - REDIS_CALL_TIMEOUT_BUDGET_MILLIS));
        List<AuthSession> pending = new ArrayList<>(invalidatedSessions);
        Map<Long, Integer> attemptsBySession = new HashMap<>();
        Map<Long, RuntimeException> lastErrors = new HashMap<>();
        int round = 0;
        while (!pending.isEmpty() && round < MAX_ROUNDS) {
            round++;
            List<AuthSession> failed = new ArrayList<>();
            for (AuthSession session : pending) {
                if (System.nanoTime() >= deadlineNanos) {
                    failed.add(session);
                    continue;
                }
                attemptsBySession.merge(session.id(), 1, Integer::sum);
                try {
                    activeSessionStore.delete(session.tokenDigest());
                } catch (RuntimeException exception) {
                    lastErrors.put(session.id(), exception);
                    failed.add(session);
                }
            }
            pending = failed;
            if (pending.isEmpty() || round >= MAX_ROUNDS) {
                break;
            }
            long remainingMillis = TimeUnit.NANOSECONDS.toMillis(deadlineNanos - System.nanoTime());
            if (remainingMillis <= 0) {
                break;
            }
            long backoffMillis = BASE_BACKOFF_MILLIS * (1L << (round - 1));
            sleepMillis(Math.min(backoffMillis, remainingMillis));
        }
        if (!pending.isEmpty()) {
            for (AuthSession session : pending) {
                LOGGER.error(
                        "[P1-ALERT] Redis 活跃会话索引清理失败，已标记待补偿 sessionId={} userId={} attempts={}",
                        session.id(),
                        session.userId(),
                        attemptsBySession.getOrDefault(session.id(), 0),
                        lastErrors.get(session.id()));
            }
            markPending(pending.stream().map(AuthSession::id).toList());
        }
    }

    private void sleepMillis(long millis) {
        if (millis <= 0) {
            return;
        }
        try {
            Thread.sleep(millis);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    private void markPending(List<Long> sessionIds) {
        try {
            if (sessionIds.size() == 1) {
                sessionRepository.markRedisCleanupPending(sessionIds.get(0));
            } else {
                sessionRepository.markRedisCleanupPendingBatch(sessionIds);
            }
        } catch (RuntimeException exception) {
            LOGGER.error(
                    "[P1-ALERT] 标记会话 Redis 清理待补偿失败，需运维按 auth_session 补偿 sessionIds={}",
                    sessionIds,
                    exception);
        }
    }
}
