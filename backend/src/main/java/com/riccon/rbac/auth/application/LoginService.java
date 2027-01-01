package com.riccon.rbac.auth.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.riccon.rbac.audit.api.AuditConstants;
import com.riccon.rbac.audit.api.AuditWriter;
import com.riccon.rbac.audit.api.LoginLogCommand;
import com.riccon.rbac.auth.domain.AccountMasker;
import com.riccon.rbac.auth.domain.ActiveSessionStore;
import com.riccon.rbac.auth.domain.AuthSession;
import com.riccon.rbac.auth.domain.Credential;
import com.riccon.rbac.auth.domain.CredentialRepository;
import com.riccon.rbac.auth.domain.LoginFailureReason;
import com.riccon.rbac.auth.domain.PasswordVerifier;
import com.riccon.rbac.auth.domain.SecurityPolicy;
import com.riccon.rbac.auth.domain.SessionCacheValue;
import com.riccon.rbac.auth.domain.SessionRepository;
import com.riccon.rbac.auth.domain.TokenDigest;
import com.riccon.rbac.auth.domain.TokenGenerator;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;
import com.riccon.rbac.user.api.UserLoginInfo;
import com.riccon.rbac.user.api.UserQueryApi;

/**
 * 登录认证应用服务：按频率限制、验证码、账号启用、锁定与密码顺序校验，成功创建会话并写日志。
 */
@Service
public class LoginService {

    private static final Logger LOGGER = LoggerFactory.getLogger(LoginService.class);
    private static final int FAILURE_LOG_MAX_ATTEMPTS = 3;
    private static final long MILLIS_PER_MINUTE = 60_000L;
    private static final int ZONE_OFFSET_HOURS = 8;

    private final LoginRateLimitService loginRateLimitService;
    private final CaptchaService captchaService;
    private final UserQueryApi userQueryApi;
    private final CredentialRepository credentialRepository;
    private final SessionRepository sessionRepository;
    private final ActiveSessionStore activeSessionStore;
    private final AuditWriter auditWriter;
    private final PasswordVerifier passwordVerifier;
    private final SecurityPolicyProvider securityPolicyProvider;
    private final TokenGenerator tokenGenerator;
    private final Clock clock;
    private final TransactionTemplate transactionTemplate;

    public LoginService(
            LoginRateLimitService loginRateLimitService,
            CaptchaService captchaService,
            UserQueryApi userQueryApi,
            CredentialRepository credentialRepository,
            SessionRepository sessionRepository,
            ActiveSessionStore activeSessionStore,
            AuditWriter auditWriter,
            PasswordVerifier passwordVerifier,
            SecurityPolicyProvider securityPolicyProvider,
            TokenGenerator tokenGenerator,
            Clock clock,
            PlatformTransactionManager transactionManager) {
        this.loginRateLimitService = loginRateLimitService;
        this.captchaService = captchaService;
        this.userQueryApi = userQueryApi;
        this.credentialRepository = credentialRepository;
        this.sessionRepository = sessionRepository;
        this.activeSessionStore = activeSessionStore;
        this.auditWriter = auditWriter;
        this.passwordVerifier = passwordVerifier;
        this.securityPolicyProvider = securityPolicyProvider;
        this.tokenGenerator = tokenGenerator;
        this.clock = clock;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    /**
     * 执行登录认证，成功返回令牌与脱敏用户摘要，失败按错误码抛出业务异常。
     */
    public LoginView login(
            String loginAccount, String password, String captchaId, String captchaCode, String sourceIp) {
        if (!loginRateLimitService.tryAcquire(loginAccount, sourceIp)) {
            recordFailure(loginAccount, sourceIp, LoginFailureReason.RATE_LIMITED);
            throw new BusinessException(ApiErrorCode.AUTH_RATE_LIMITED);
        }
        if (!captchaService.validateAndConsume(captchaId, captchaCode)) {
            recordFailure(loginAccount, sourceIp, LoginFailureReason.CAPTCHA_INVALID);
            throw new BusinessException(ApiErrorCode.AUTH_CAPTCHA_INVALID);
        }
        Optional<UserLoginInfo> userOptional = userQueryApi.findByLoginAccount(loginAccount);
        if (userOptional.isEmpty()) {
            recordFailure(loginAccount, sourceIp, LoginFailureReason.BAD_CREDENTIALS);
            throw new BusinessException(ApiErrorCode.AUTH_BAD_CREDENTIALS);
        }
        UserLoginInfo user = userOptional.get();
        if (!user.isEnabled()) {
            recordFailure(loginAccount, sourceIp, LoginFailureReason.ACCOUNT_DISABLED);
            throw new BusinessException(ApiErrorCode.AUTH_ACCOUNT_DISABLED);
        }
        Credential credential = credentialRepository.findByUserId(user.userId()).orElse(null);
        if (credential == null) {
            recordFailure(loginAccount, sourceIp, LoginFailureReason.BAD_CREDENTIALS);
            throw new BusinessException(ApiErrorCode.AUTH_BAD_CREDENTIALS);
        }
        SecurityPolicy policy = securityPolicyProvider.currentPolicy();
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.MILLIS);
        if (credential.lockUntilTime() != null && credential.lockUntilTime().isAfter(now)) {
            long remainingMinutes = remainingMinutes(now, credential.lockUntilTime());
            recordFailure(loginAccount, sourceIp, LoginFailureReason.ACCOUNT_LOCKED);
            throw new BusinessException(
                    ApiErrorCode.AUTH_ACCOUNT_LOCKED, "账号已锁定，剩余 " + remainingMinutes + " 分钟");
        }
        boolean lockExpired = credential.lockUntilTime() != null
                && !credential.lockUntilTime().isAfter(now);
        int baseFailedCount = lockExpired ? 0 : credential.failedAttemptCount();
        if (!passwordVerifier.matches(password, credential.passwordHash())) {
            updateFailedAttempt(credential, baseFailedCount, lockExpired, policy, now);
            recordFailure(loginAccount, sourceIp, LoginFailureReason.WRONG_PASSWORD);
            throw new BusinessException(ApiErrorCode.AUTH_BAD_CREDENTIALS);
        }
        return completeSuccessfulLogin(user, credential, policy, now, sourceIp);
    }

    private void updateFailedAttempt(
            Credential credential,
            int baseFailedCount,
            boolean lockExpired,
            SecurityPolicy policy,
            LocalDateTime now) {
        int newFailedCount = baseFailedCount + 1;
        boolean updated;
        if (newFailedCount >= policy.loginFailThreshold()) {
            LocalDateTime lockUntil = now.plusMinutes(policy.loginLockMinutes());
            updated = credentialRepository.updateFailedCountAndLock(
                    credential.id(), credential.version(), newFailedCount, lockUntil);
        } else if (lockExpired) {
            updated = credentialRepository.updateFailedCountAndClearLock(
                    credential.id(), credential.version(), newFailedCount);
        } else {
            updated = credentialRepository.updateFailedCount(
                    credential.id(), credential.version(), newFailedCount);
        }
        if (!updated) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
    }

    private LoginView completeSuccessfulLogin(
            UserLoginInfo user, Credential credential, SecurityPolicy policy, LocalDateTime now, String sourceIp) {
        LocalDateTime absoluteExpireTime = now.plusHours(policy.sessionAbsoluteHours());
        String token = tokenGenerator.generate();
        String tokenDigest = TokenDigest.sha256Hex(token);
        long ttlSeconds = Math.min(
                policy.sessionIdleMinutes() * 60L, policy.sessionAbsoluteHours() * 3600L);
        SessionCacheValue cacheValue = new SessionCacheValue(
                user.userId(),
                toEpochMillis(now),
                toEpochMillis(now),
                sourceIp,
                toEpochMillis(absoluteExpireTime));
        activeSessionStore.save(tokenDigest, cacheValue, ttlSeconds);
        try {
            transactionTemplate.executeWithoutResult(status -> persistLoginSuccess(
                    user, credential, tokenDigest, now, absoluteExpireTime, sourceIp));
        } catch (RuntimeException exception) {
            compensateRedisSession(tokenDigest);
            throw exception;
        }
        return buildLoginView(user, credential, policy, now, token, absoluteExpireTime);
    }

    private void persistLoginSuccess(
            UserLoginInfo user,
            Credential credential,
            String tokenDigest,
            LocalDateTime now,
            LocalDateTime absoluteExpireTime,
            String sourceIp) {
        boolean updated = credentialRepository.resetFailureState(credential.id(), credential.version());
        if (!updated) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        sessionRepository.insert(
                user.userId(),
                tokenDigest,
                now,
                now,
                sourceIp,
                absoluteExpireTime,
                AuthSession.STATUS_ACTIVE);
        auditWriter.writeLoginLog(new LoginLogCommand(
                now,
                user.loginAccount(),
                AuditConstants.LOGIN_EVENT_SUCCESS,
                sourceIp,
                AuditConstants.RESULT_SUCCESS,
                "",
                0L,
                ""));
    }

    private void compensateRedisSession(String tokenDigest) {
        try {
            activeSessionStore.delete(tokenDigest);
        } catch (RuntimeException cleanupException) {
            LOGGER.error("登录失败后清理 Redis 活跃会话索引失败", cleanupException);
        }
    }

    private LoginView buildLoginView(
            UserLoginInfo user,
            Credential credential,
            SecurityPolicy policy,
            LocalDateTime now,
            String token,
            LocalDateTime absoluteExpireTime) {
        boolean passwordExpired = credential.passwordChangedTime() != null
                && credential.passwordChangedTime().plusDays(policy.passwordExpireDays()).isBefore(now);
        OffsetDateTime expiresAt = OffsetDateTime.ofInstant(
                toInstant(absoluteExpireTime), ZoneOffset.ofHours(ZONE_OFFSET_HOURS));
        LoginUserView userView = new LoginUserView(
                String.valueOf(user.userId()),
                AccountMasker.maskLoginAccount(user.loginAccount()),
                AccountMasker.maskRealName(user.realName()),
                String.valueOf(user.deptId()));
        return new LoginView(
                token,
                expiresAt.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                credential.passwordChangeRequired(),
                passwordExpired,
                userView);
    }

    private void recordFailure(String loginAccount, String sourceIp, LoginFailureReason reason) {
        for (int attempt = 1; attempt <= FAILURE_LOG_MAX_ATTEMPTS; attempt++) {
            try {
                auditWriter.writeLoginLog(new LoginLogCommand(
                        LocalDateTime.now(clock).truncatedTo(ChronoUnit.MILLIS),
                        loginAccount,
                        AuditConstants.LOGIN_EVENT_FAILURE,
                        sourceIp,
                        AuditConstants.RESULT_FAILURE,
                        reason.getReason(),
                        0L,
                        ""));
                return;
            } catch (RuntimeException exception) {
                if (attempt == FAILURE_LOG_MAX_ATTEMPTS) {
                    LOGGER.error("写登录失败日志失败，原因保留原业务响应 loginAccount={}", loginAccount, exception);
                }
            }
        }
    }

    private long remainingMinutes(LocalDateTime now, LocalDateTime lockUntil) {
        long millis = Duration.between(now, lockUntil).toMillis();
        return Math.max(1L, (millis + MILLIS_PER_MINUTE - 1) / MILLIS_PER_MINUTE);
    }

    private long toEpochMillis(LocalDateTime dateTime) {
        return dateTime.atZone(clock.getZone()).toInstant().toEpochMilli();
    }

    private Instant toInstant(LocalDateTime dateTime) {
        return dateTime.atZone(clock.getZone()).toInstant();
    }
}
