package com.riccon.rbac.auth.application;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;

import com.riccon.rbac.auth.domain.ActiveSessionStore;
import com.riccon.rbac.auth.domain.AuthSession;
import com.riccon.rbac.auth.domain.SecurityPolicy;
import com.riccon.rbac.auth.domain.SessionCacheValue;
import com.riccon.rbac.auth.domain.SessionRepository;

/**
 * Redis 活跃会话索引受控重建任务：启动自检或运维触发时按 auth_session 保守重建缺失的活跃索引。
 */
@Service
@Order(Ordered.LOWEST_PRECEDENCE)
public class ActiveSessionIndexRebuilder implements ApplicationRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(ActiveSessionIndexRebuilder.class);
    private static final int MAX_REBUILD_SCAN = 1000;
    private static final long THROTTLE_MARGIN_SECONDS = 60L;
    private static final long MILLIS_PER_SECOND = 1000L;

    private final ActiveSessionStore activeSessionStore;
    private final SessionRepository sessionRepository;
    private final SecurityPolicyProvider securityPolicyProvider;
    private final Clock clock;

    public ActiveSessionIndexRebuilder(
            ActiveSessionStore activeSessionStore,
            SessionRepository sessionRepository,
            SecurityPolicyProvider securityPolicyProvider,
            Clock clock) {
        this.activeSessionStore = activeSessionStore;
        this.sessionRepository = sessionRepository;
        this.securityPolicyProvider = securityPolicyProvider;
        this.clock = clock;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            int rebuilt = rebuildMissingActiveSessions();
            LOGGER.info("启动自检完成 Redis 活跃会话索引重建 missingRebuiltCount={}", rebuilt);
        } catch (RuntimeException exception) {
            LOGGER.error("启动自检重建 Redis 活跃会话索引失败，认证入口保持失败关闭", exception);
        }
    }

    /**
     * 按 auth_session 中未失效、未过期且不在 60 秒节流余量内的记录补建缺失活跃索引，返回补建条数。
     */
    public int rebuildMissingActiveSessions() {
        SecurityPolicy policy = securityPolicyProvider.currentPolicy();
        LocalDateTime now = LocalDateTime.now(clock);
        List<AuthSession> candidates = sessionRepository.findActiveForRebuild(now, MAX_REBUILD_SCAN);
        int rebuilt = 0;
        for (AuthSession session : candidates) {
            if (!shouldRebuild(session, now, policy.sessionIdleMinutes())) {
                continue;
            }
            if (activeSessionStore.find(session.tokenDigest()).isPresent()) {
                continue;
            }
            long ttlSeconds = calculateTtlSeconds(session, now, policy.sessionIdleMinutes());
            if (ttlSeconds <= 0) {
                continue;
            }
            activeSessionStore.save(session.tokenDigest(), toCacheValue(session), ttlSeconds);
            rebuilt++;
        }
        return rebuilt;
    }

    private boolean shouldRebuild(AuthSession session, LocalDateTime now, int idleMinutes) {
        if (session.sessionStatus() != AuthSession.STATUS_ACTIVE || session.invalidTime() != null) {
            return false;
        }
        if (session.lastActiveTime() == null || session.absoluteExpireTime() == null) {
            return false;
        }
        if (!session.absoluteExpireTime().isAfter(now)) {
            return false;
        }
        // 保守剔除处于最后 60 秒节流余量内的记录，避免使用未落库的最后活动时间。
        return session.lastActiveTime()
                .plusMinutes(idleMinutes)
                .minusSeconds(THROTTLE_MARGIN_SECONDS)
                .isAfter(now);
    }

    private long calculateTtlSeconds(AuthSession session, LocalDateTime now, int idleMinutes) {
        long idleRemainingMillis = Duration.between(
                now, session.lastActiveTime().plusMinutes(idleMinutes)).toMillis();
        long absoluteRemainingMillis = Duration.between(now, session.absoluteExpireTime()).toMillis();
        long remainingMillis = Math.min(idleRemainingMillis, absoluteRemainingMillis);
        return remainingMillis / MILLIS_PER_SECOND;
    }

    private SessionCacheValue toCacheValue(AuthSession session) {
        return new SessionCacheValue(
                session.userId(),
                toEpochMillis(session.loginTime()),
                toEpochMillis(session.lastActiveTime()),
                session.sourceIp(),
                toEpochMillis(session.absoluteExpireTime()));
    }

    private long toEpochMillis(LocalDateTime dateTime) {
        return dateTime.atZone(clock.getZone()).toInstant().toEpochMilli();
    }
}
