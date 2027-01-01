package com.riccon.rbac.auth.application;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

import com.riccon.rbac.audit.api.AuditWriter;
import com.riccon.rbac.audit.api.LoginLogCommand;
import com.riccon.rbac.audit.api.OperationLogCommand;
import com.riccon.rbac.auth.domain.ActiveSessionStore;
import com.riccon.rbac.auth.domain.AuthSession;
import com.riccon.rbac.auth.domain.CaptchaChallenge;
import com.riccon.rbac.auth.domain.CaptchaCodeGenerator;
import com.riccon.rbac.auth.domain.CaptchaImageGateway;
import com.riccon.rbac.auth.domain.CaptchaStore;
import com.riccon.rbac.auth.domain.Credential;
import com.riccon.rbac.auth.domain.CredentialRepository;
import com.riccon.rbac.auth.domain.LoginRateLimiter;
import com.riccon.rbac.auth.domain.PasswordVerifier;
import com.riccon.rbac.auth.domain.RateLimiter;
import com.riccon.rbac.auth.domain.SecurityPolicyRepository;
import com.riccon.rbac.auth.domain.SessionCacheValue;
import com.riccon.rbac.auth.domain.SessionRepository;
import com.riccon.rbac.auth.domain.TokenGenerator;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;
import com.riccon.rbac.user.api.UserAccessInfo;
import com.riccon.rbac.user.api.UserLoginInfo;
import com.riccon.rbac.user.api.UserQueryApi;

/**
 * 认证应用层纯内存单元测试替身集合，不依赖 Spring 容器、数据库或 Redis。
 */
final class AuthTestDoubles {

    private AuthTestDoubles() {
    }

    static final class NoOpTransactionManager extends AbstractPlatformTransactionManager {
        @Override
        protected Object doGetTransaction() throws TransactionException {
            return new Object();
        }

        @Override
        protected void doBegin(Object transaction, TransactionDefinition definition) throws TransactionException {
            // 单元测试不开启真实数据库事务。
        }

        @Override
        protected void doCommit(DefaultTransactionStatus status) throws TransactionException {
            // 单元测试无需提交真实事务。
        }

        @Override
        protected void doRollback(DefaultTransactionStatus status) throws TransactionException {
            // 单元测试无需回滚真实事务。
        }
    }

    static final class InMemoryCredentialRepository implements CredentialRepository {
        private Credential credential;
        private boolean failOnReset;

        InMemoryCredentialRepository(Credential credential) {
            this.credential = credential;
        }

        void setCredential(Credential credential) {
            this.credential = credential;
        }

        void setFailOnReset(boolean failOnReset) {
            this.failOnReset = failOnReset;
        }

        Credential current() {
            return credential;
        }

        @Override
        public Optional<Credential> findByUserId(long userId) {
            if (credential == null || credential.userId() != userId) {
                return Optional.empty();
            }
            return Optional.of(credential);
        }

        @Override
        public boolean updateFailedCount(long id, int version, int failedAttemptCount) {
            if (!matches(id, version)) {
                return false;
            }
            credential = new Credential(credential.id(), credential.userId(), credential.passwordHash(),
                    credential.passwordChangedTime(), failedAttemptCount, credential.lockUntilTime(),
                    credential.passwordChangeRequired(), version + 1);
            return true;
        }

        @Override
        public boolean updateFailedCountAndClearLock(long id, int version, int failedAttemptCount) {
            if (!matches(id, version)) {
                return false;
            }
            credential = new Credential(credential.id(), credential.userId(), credential.passwordHash(),
                    credential.passwordChangedTime(), failedAttemptCount, null,
                    credential.passwordChangeRequired(), version + 1);
            return true;
        }

        @Override
        public boolean updateFailedCountAndLock(
                long id, int version, int failedAttemptCount, LocalDateTime lockUntilTime) {
            if (!matches(id, version)) {
                return false;
            }
            credential = new Credential(credential.id(), credential.userId(), credential.passwordHash(),
                    credential.passwordChangedTime(), failedAttemptCount, lockUntilTime,
                    credential.passwordChangeRequired(), version + 1);
            return true;
        }

        @Override
        public boolean resetFailureState(long id, int version) {
            if (failOnReset) {
                throw new IllegalStateException("模拟凭证更新失败");
            }
            if (!matches(id, version)) {
                return false;
            }
            credential = new Credential(credential.id(), credential.userId(), credential.passwordHash(),
                    credential.passwordChangedTime(), 0, null,
                    credential.passwordChangeRequired(), version + 1);
            return true;
        }

        private boolean matches(long id, int version) {
            return credential != null && credential.id() == id && credential.version() == version;
        }
    }

    static final class InMemorySessionRepository implements SessionRepository {
        private final List<AuthSession> sessions = new ArrayList<>();
        private boolean failOnInsert;
        private int lastActiveUpdates;
        private List<AuthSession> rebuildCandidates = List.of();

        void setFailOnInsert(boolean failOnInsert) {
            this.failOnInsert = failOnInsert;
        }

        void setRebuildCandidates(List<AuthSession> rebuildCandidates) {
            this.rebuildCandidates = rebuildCandidates;
        }

        List<AuthSession> sessions() {
            return sessions;
        }

        int lastActiveUpdates() {
            return lastActiveUpdates;
        }

        @Override
        public void insert(
                long userId,
                String tokenDigest,
                LocalDateTime loginTime,
                LocalDateTime lastActiveTime,
                String sourceIp,
                LocalDateTime absoluteExpireTime,
                int sessionStatus) {
            if (failOnInsert) {
                throw new IllegalStateException("模拟会话写入失败");
            }
            sessions.add(new AuthSession(
                    sessions.size() + 1L, userId, tokenDigest, loginTime, lastActiveTime, sourceIp,
                    absoluteExpireTime, sessionStatus, null, 0, 0));
        }

        @Override
        public Optional<AuthSession> findByTokenDigest(String tokenDigest) {
            return sessions.stream()
                    .filter(session -> session.tokenDigest().equals(tokenDigest))
                    .findFirst();
        }

        @Override
        public void updateLastActive(long id, int version, LocalDateTime lastActiveTime) {
            lastActiveUpdates++;
            for (int index = 0; index < sessions.size(); index++) {
                AuthSession session = sessions.get(index);
                if (session.id() == id) {
                    sessions.set(index, new AuthSession(session.id(), session.userId(), session.tokenDigest(),
                            session.loginTime(), lastActiveTime, session.sourceIp(), session.absoluteExpireTime(),
                            session.sessionStatus(), session.invalidTime(), session.redisCleanupPending(),
                            version + 1));
                }
            }
        }

        @Override
        public void markExpired(long id, int version, LocalDateTime invalidTime) {
            for (int index = 0; index < sessions.size(); index++) {
                AuthSession session = sessions.get(index);
                if (session.id() == id) {
                    sessions.set(index, new AuthSession(session.id(), session.userId(), session.tokenDigest(),
                            session.loginTime(), session.lastActiveTime(), session.sourceIp(),
                            session.absoluteExpireTime(), 2, invalidTime, session.redisCleanupPending(),
                            version + 1));
                }
            }
        }

        @Override
        public List<AuthSession> findActiveForRebuild(LocalDateTime now, int limit) {
            return rebuildCandidates;
        }
    }

    static final class InMemoryActiveSessionStore implements ActiveSessionStore {
        private final Map<String, SessionCacheValue> values = new HashMap<>();
        private final Map<String, Long> ttls = new HashMap<>();
        private final List<String> deleted = new ArrayList<>();
        private boolean failOnSave;
        private boolean failOnFind;

        void setFailOnSave(boolean failOnSave) {
            this.failOnSave = failOnSave;
        }

        void setFailOnFind(boolean failOnFind) {
            this.failOnFind = failOnFind;
        }

        Map<String, SessionCacheValue> values() {
            return values;
        }

        Map<String, Long> ttls() {
            return ttls;
        }

        List<String> deleted() {
            return deleted;
        }

        @Override
        public void save(String tokenDigest, SessionCacheValue value, long ttlSeconds) {
            if (failOnSave) {
                throw new BusinessException(ApiErrorCode.COMMON_SERVICE_BUSY);
            }
            values.put(tokenDigest, value);
            ttls.put(tokenDigest, ttlSeconds);
        }

        @Override
        public Optional<SessionCacheValue> find(String tokenDigest) {
            if (failOnFind) {
                throw new BusinessException(ApiErrorCode.COMMON_SERVICE_BUSY);
            }
            return Optional.ofNullable(values.get(tokenDigest));
        }

        @Override
        public void delete(String tokenDigest) {
            deleted.add(tokenDigest);
            values.remove(tokenDigest);
            ttls.remove(tokenDigest);
        }
    }

    static final class CapturingAuditWriter implements AuditWriter {
        private final List<LoginLogCommand> loginLogs = new ArrayList<>();
        private final List<OperationLogCommand> operationLogs = new ArrayList<>();
        private boolean failOnLoginLog;

        void setFailOnLoginLog(boolean failOnLoginLog) {
            this.failOnLoginLog = failOnLoginLog;
        }

        List<LoginLogCommand> loginLogs() {
            return loginLogs;
        }

        @Override
        public void writeLoginLog(LoginLogCommand command) {
            if (failOnLoginLog) {
                throw new IllegalStateException("模拟审计写入失败");
            }
            loginLogs.add(command);
        }

        @Override
        public void writeOperationLog(OperationLogCommand command) {
            operationLogs.add(command);
        }
    }

    static final class FixedPasswordVerifier implements PasswordVerifier {
        private final String expectedRawPassword;
        private final String expectedHash;

        FixedPasswordVerifier(String expectedRawPassword, String expectedHash) {
            this.expectedRawPassword = expectedRawPassword;
            this.expectedHash = expectedHash;
        }

        @Override
        public boolean matches(String rawPassword, String passwordHash) {
            return expectedRawPassword.equals(rawPassword) && expectedHash.equals(passwordHash);
        }
    }

    static final class FixedTokenGenerator implements TokenGenerator {
        private final String token;

        FixedTokenGenerator(String token) {
            this.token = token;
        }

        @Override
        public String generate() {
            return token;
        }
    }

    static final class InMemorySecurityPolicyRepository implements SecurityPolicyRepository {
        private final Map<String, Integer> values = new LinkedHashMap<>();

        void put(String key, int value) {
            values.put(key, value);
        }

        @Override
        public Map<String, Integer> loadPolicyValues() {
            return values;
        }
    }

    static final class InMemoryLoginRateLimiter implements LoginRateLimiter {
        private boolean allowed = true;
        private int invocations;

        void setAllowed(boolean allowed) {
            this.allowed = allowed;
        }

        int invocations() {
            return invocations;
        }

        @Override
        public boolean tryAcquire(
                String accountKey,
                String ipKey,
                int accountLimit,
                int ipLimit,
                int windowSeconds,
                long nowMillis) {
            invocations++;
            return allowed;
        }
    }

    static final class InMemoryRateLimiter implements RateLimiter {
        private boolean allowed = true;
        private int invocations;
        private String lastKey;
        private int lastLimit;
        private int lastWindowSeconds;

        void setAllowed(boolean allowed) {
            this.allowed = allowed;
        }

        int invocations() {
            return invocations;
        }

        String lastKey() {
            return lastKey;
        }

        int lastLimit() {
            return lastLimit;
        }

        int lastWindowSeconds() {
            return lastWindowSeconds;
        }

        @Override
        public boolean tryAcquire(String key, int limit, int windowSeconds, long nowMillis) {
            invocations++;
            lastKey = key;
            lastLimit = limit;
            lastWindowSeconds = windowSeconds;
            return allowed;
        }
    }

    static final class InMemoryCaptchaStore implements CaptchaStore {
        private final Map<String, CaptchaChallenge> challenges = new HashMap<>();
        private final List<Integer> ttls = new ArrayList<>();
        private int consumeCalls;
        private boolean failOnSave;
        private boolean failOnConsume;

        void setFailOnSave(boolean failOnSave) {
            this.failOnSave = failOnSave;
        }

        void setFailOnConsume(boolean failOnConsume) {
            this.failOnConsume = failOnConsume;
        }

        Map<String, CaptchaChallenge> challenges() {
            return challenges;
        }

        List<Integer> ttls() {
            return ttls;
        }

        int consumeCalls() {
            return consumeCalls;
        }

        @Override
        public void save(String captchaId, CaptchaChallenge challenge, int ttlSeconds) {
            if (failOnSave) {
                throw new BusinessException(ApiErrorCode.COMMON_SERVICE_BUSY);
            }
            challenges.put(captchaId, challenge);
            ttls.add(ttlSeconds);
        }

        @Override
        public Optional<CaptchaChallenge> consume(String captchaId) {
            consumeCalls++;
            if (failOnConsume) {
                throw new BusinessException(ApiErrorCode.COMMON_SERVICE_BUSY);
            }
            return Optional.ofNullable(challenges.remove(captchaId));
        }
    }

    static final class FakeCaptchaImageGateway implements CaptchaImageGateway {
        private final String base64;

        FakeCaptchaImageGateway(String base64) {
            this.base64 = base64;
        }

        @Override
        public String render(String captchaCode) {
            return base64;
        }
    }

    static final class FixedCaptchaCodeGenerator implements CaptchaCodeGenerator {
        private final String code;

        FixedCaptchaCodeGenerator(String code) {
            this.code = code;
        }

        @Override
        public String generate() {
            return code;
        }
    }

    static final class InMemoryUserQueryApi implements UserQueryApi {
        private final Map<String, UserLoginInfo> users = new HashMap<>();
        private final Map<Long, Set<Long>> roleIds = new HashMap<>();
        private int findByLoginAccountCalls;
        private int findAccessCalls;

        void addUser(long userId, String loginAccount, String realName, int enableStatus) {
            users.put(loginAccount, new UserLoginInfo(userId, loginAccount, realName, 1L, enableStatus));
            roleIds.putIfAbsent(userId, Set.of());
        }

        void setRoleIds(long userId, Set<Long> roles) {
            roleIds.put(userId, roles);
        }

        int findByLoginAccountCalls() {
            return findByLoginAccountCalls;
        }

        int findAccessCalls() {
            return findAccessCalls;
        }

        @Override
        public Optional<UserLoginInfo> findByLoginAccount(String loginAccount) {
            findByLoginAccountCalls++;
            return Optional.ofNullable(users.get(loginAccount));
        }

        @Override
        public Optional<UserAccessInfo> findAccessByUserId(long userId) {
            findAccessCalls++;
            return users.values().stream()
                    .filter(user -> user.userId() == userId)
                    .findFirst()
                    .map(user -> new UserAccessInfo(
                            user.userId(), user.loginAccount(), user.realName(), user.deptId(),
                            user.enableStatus(), roleIds.getOrDefault(userId, Set.of())));
        }
    }
}
