package com.riccon.rbac.auth.application;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.riccon.rbac.auth.api.SessionValidator;
import com.riccon.rbac.auth.domain.ActiveSessionStore;
import com.riccon.rbac.auth.domain.AuthSession;
import com.riccon.rbac.auth.domain.Credential;
import com.riccon.rbac.auth.domain.CredentialRepository;
import com.riccon.rbac.auth.domain.SecurityPolicy;
import com.riccon.rbac.auth.domain.SessionCacheValue;
import com.riccon.rbac.auth.domain.SessionRepository;
import com.riccon.rbac.auth.domain.TokenDigest;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.user.api.UserAccessInfo;
import com.riccon.rbac.user.api.UserQueryApi;

/**
 * 会话校验实现：Redis 活跃索引命中后复核 MySQL auth_session 状态与绝对有效期，
 * 校验用户启用状态、按不超过 60 秒节流写回最后活动时间，并将空闲/绝对过期会话标记为 EXPIRED。
 */
@Service
public class SessionValidationService implements SessionValidator {

    private static final Logger LOGGER = LoggerFactory.getLogger(SessionValidationService.class);
    private static final long LAST_ACTIVE_THROTTLE_SECONDS = 60L;
    private static final long MILLIS_PER_SECOND = 1000L;

    private final ActiveSessionStore activeSessionStore;
    private final SessionRepository sessionRepository;
    private final UserQueryApi userQueryApi;
    private final CredentialRepository credentialRepository;
    private final SecurityPolicyProvider securityPolicyProvider;
    private final Clock clock;

    public SessionValidationService(
            ActiveSessionStore activeSessionStore,
            SessionRepository sessionRepository,
            UserQueryApi userQueryApi,
            CredentialRepository credentialRepository,
            SecurityPolicyProvider securityPolicyProvider,
            Clock clock) {
        this.activeSessionStore = activeSessionStore;
        this.sessionRepository = sessionRepository;
        this.userQueryApi = userQueryApi;
        this.credentialRepository = credentialRepository;
        this.securityPolicyProvider = securityPolicyProvider;
        this.clock = clock;
    }

    @Override
    public Optional<AuthContext> validate(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return Optional.empty();
        }
        String tokenDigest = TokenDigest.sha256Hex(rawToken);
        Instant now = clock.instant();
        SecurityPolicy policy = securityPolicyProvider.currentPolicy();
        LocalDateTime nowLocal = LocalDateTime.ofInstant(now, clock.getZone());
        SessionCacheValue cached = activeSessionStore.find(tokenDigest).orElse(null);
        if (cached == null) {
            expireDatabaseSessionIfNeeded(tokenDigest, nowLocal, policy, false);
            return Optional.empty();
        }
        long idleMillis = policy.sessionIdleMinutes() * 60_000L;
        boolean idleExpired = now.toEpochMilli() - cached.lastActiveTimeMillis() >= idleMillis;
        boolean absoluteExpired = now.toEpochMilli() >= cached.absoluteExpireMillis();
        if (idleExpired || absoluteExpired) {
            expireDatabaseSessionIfNeeded(tokenDigest, nowLocal, policy, true);
            deleteIndexQuietly(tokenDigest);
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
        if (!session.absoluteExpireTime().isAfter(nowLocal)) {
            markExpiredQuietly(session, nowLocal);
            deleteIndexQuietly(tokenDigest);
            return Optional.empty();
        }
        Optional<UserAccessInfo> accessOptional = userQueryApi.findAccessByUserId(session.userId());
        if (accessOptional.isEmpty() || !accessOptional.get().isEnabled()) {
            return Optional.empty();
        }
        UserAccessInfo access = accessOptional.get();
        refreshActiveIndex(tokenDigest, cached, now, policy);
        updateLastActiveIfNeeded(session, nowLocal);
        Credential credential = credentialRepository.findByUserId(session.userId()).orElse(null);
        boolean passwordChangeRequired = credential != null && credential.passwordChangeRequired();
        boolean passwordExpired = credential != null
                && credential.passwordChangedTime() != null
                && credential.passwordChangedTime().plusDays(policy.passwordExpireDays()).isBefore(nowLocal);
        return Optional.of(new AuthContext(
                access.userId(),
                access.loginAccount(),
                access.realName(),
                access.deptId(),
                tokenDigest,
                passwordChangeRequired,
                passwordExpired));
    }

    private void expireDatabaseSessionIfNeeded(
            String tokenDigest, LocalDateTime nowLocal, SecurityPolicy policy, boolean cacheExpired) {
        Optional<AuthSession> sessionOptional = sessionRepository.findByTokenDigest(tokenDigest);
        if (sessionOptional.isEmpty()) {
            return;
        }
        AuthSession session = sessionOptional.get();
        if (session.sessionStatus() != AuthSession.STATUS_ACTIVE || session.invalidTime() != null) {
            return;
        }
        boolean expired = cacheExpired || isExpiredInDatabase(session, nowLocal, policy);
        if (expired) {
            markExpiredQuietly(session, nowLocal);
        }
    }

    private boolean isExpiredInDatabase(AuthSession session, LocalDateTime nowLocal, SecurityPolicy policy) {
        if (!session.absoluteExpireTime().isAfter(nowLocal)) {
            return true;
        }
        if (session.lastActiveTime() == null) {
            return true;
        }
        return !session.lastActiveTime().plusMinutes(policy.sessionIdleMinutes()).isAfter(nowLocal);
    }

    private void markExpiredQuietly(AuthSession session, LocalDateTime nowLocal) {
        try {
            sessionRepository.markExpired(session.id(), session.version(), nowLocal);
        } catch (RuntimeException exception) {
            LOGGER.warn("标记过期会话失败 sessionId={} userId={}", session.id(), session.userId(), exception);
        }
    }

    private void deleteIndexQuietly(String tokenDigest) {
        try {
            activeSessionStore.delete(tokenDigest);
        } catch (RuntimeException exception) {
            LOGGER.warn("清理到期会话 Redis 活跃索引失败", exception);
        }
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
