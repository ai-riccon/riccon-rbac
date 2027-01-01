package com.riccon.rbac.auth.application;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.riccon.rbac.auth.api.SessionValidator;
import com.riccon.rbac.auth.domain.ActiveSessionStore;
import com.riccon.rbac.auth.domain.AuthSession;
import com.riccon.rbac.auth.domain.SecurityPolicy;
import com.riccon.rbac.auth.domain.SessionCacheValue;
import com.riccon.rbac.auth.domain.SessionRepository;
import com.riccon.rbac.auth.domain.TokenDigest;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.user.api.UserAccessInfo;
import com.riccon.rbac.user.api.UserQueryApi;

/**
 * 会话校验实现：Redis 活跃索引命中后复核 MySQL auth_session 状态与绝对有效期，并校验用户启用状态。
 */
@Service
public class SessionValidationService implements SessionValidator {

    private static final long LAST_ACTIVE_THROTTLE_SECONDS = 60L;
    private static final long MILLIS_PER_SECOND = 1000L;

    private final ActiveSessionStore activeSessionStore;
    private final SessionRepository sessionRepository;
    private final UserQueryApi userQueryApi;
    private final SecurityPolicyProvider securityPolicyProvider;
    private final Clock clock;

    public SessionValidationService(
            ActiveSessionStore activeSessionStore,
            SessionRepository sessionRepository,
            UserQueryApi userQueryApi,
            SecurityPolicyProvider securityPolicyProvider,
            Clock clock) {
        this.activeSessionStore = activeSessionStore;
        this.sessionRepository = sessionRepository;
        this.userQueryApi = userQueryApi;
        this.securityPolicyProvider = securityPolicyProvider;
        this.clock = clock;
    }

    @Override
    public Optional<AuthContext> validate(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return Optional.empty();
        }
        String tokenDigest = TokenDigest.sha256Hex(rawToken);
        SessionCacheValue cached = activeSessionStore.find(tokenDigest).orElse(null);
        if (cached == null) {
            return Optional.empty();
        }
        Instant now = clock.instant();
        SecurityPolicy policy = securityPolicyProvider.currentPolicy();
        long idleMillis = policy.sessionIdleMinutes() * 60_000L;
        if (now.toEpochMilli() >= cached.absoluteExpireMillis()
                || now.toEpochMilli() - cached.lastActiveTimeMillis() >= idleMillis) {
            return Optional.empty();
        }
        Optional<AuthSession> sessionOptional = sessionRepository.findByTokenDigest(tokenDigest);
        if (sessionOptional.isEmpty()) {
            return Optional.empty();
        }
        AuthSession session = sessionOptional.get();
        if (session.sessionStatus() != AuthSession.STATUS_ACTIVE || session.invalidTime() != null) {
            return Optional.empty();
        }
        LocalDateTime nowLocal = LocalDateTime.ofInstant(now, clock.getZone());
        if (!session.absoluteExpireTime().isAfter(nowLocal)) {
            return Optional.empty();
        }
        Optional<UserAccessInfo> accessOptional = userQueryApi.findAccessByUserId(session.userId());
        if (accessOptional.isEmpty() || !accessOptional.get().isEnabled()) {
            return Optional.empty();
        }
        UserAccessInfo access = accessOptional.get();
        refreshActiveIndex(tokenDigest, cached, now, policy);
        updateLastActiveIfNeeded(session, nowLocal);
        return Optional.of(new AuthContext(
                access.userId(), access.loginAccount(), access.realName(), access.deptId(), tokenDigest));
    }

    private void refreshActiveIndex(
            String tokenDigest, SessionCacheValue cached, Instant now, SecurityPolicy policy) {
        long remainingAbsoluteMillis = cached.absoluteExpireMillis() - now.toEpochMilli();
        long ttlSeconds = Math.min(
                policy.sessionIdleMinutes() * 60L,
                Math.max(1L, remainingAbsoluteMillis / MILLIS_PER_SECOND));
        SessionCacheValue refreshed = new SessionCacheValue(
                cached.userId(),
                cached.loginTimeMillis(),
                now.toEpochMilli(),
                cached.sourceIp(),
                cached.absoluteExpireMillis());
        activeSessionStore.save(tokenDigest, refreshed, ttlSeconds);
    }

    private void updateLastActiveIfNeeded(AuthSession session, LocalDateTime nowLocal) {
        LocalDateTime lastActive = session.lastActiveTime();
        if (lastActive == null || !lastActive.isAfter(nowLocal.minusSeconds(LAST_ACTIVE_THROTTLE_SECONDS))) {
            sessionRepository.updateLastActive(session.id(), session.version(), nowLocal);
        }
    }
}
