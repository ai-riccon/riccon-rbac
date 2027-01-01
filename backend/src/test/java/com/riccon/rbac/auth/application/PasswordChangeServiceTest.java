package com.riccon.rbac.auth.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.riccon.rbac.audit.api.AuditConstants;
import com.riccon.rbac.audit.api.OperationLogCommand;
import com.riccon.rbac.auth.api.SessionInvalidationApi;
import com.riccon.rbac.auth.api.SessionInvalidationResult;
import com.riccon.rbac.auth.application.AuthTestDoubles.CapturingAuditWriter;
import com.riccon.rbac.auth.application.AuthTestDoubles.InMemoryCredentialRepository;
import com.riccon.rbac.auth.application.AuthTestDoubles.InMemoryIdempotencyRecordRepository;
import com.riccon.rbac.auth.application.AuthTestDoubles.InMemorySecurityPolicyRepository;
import com.riccon.rbac.auth.application.AuthTestDoubles.NoOpTransactionManager;
import com.riccon.rbac.auth.domain.Credential;
import com.riccon.rbac.platform.MutableClock;
import com.riccon.rbac.platform.application.IdempotencyResult;
import com.riccon.rbac.platform.application.IdempotencyService;
import com.riccon.rbac.platform.config.PlatformProperties;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.platform.domain.BusinessException;

import tools.jackson.databind.ObjectMapper;

/**
 * 修改本人密码应用服务纯内存单元测试：校验顺序、凭证更新、其他会话失效、幂等重放/跨用户冲突与审计脱敏。
 */
class PasswordChangeServiceTest {

    private static final Instant BASE_INSTANT = Instant.parse("2027-01-01T02:00:00Z");
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final String OLD_PASSWORD = "Oldp1234";
    private static final String NEW_PASSWORD = "Newp5678";
    private static final String OLD_HASH = "HASH:" + OLD_PASSWORD;
    private static final AuthContext ZHANGSAN = new AuthContext(
            10L, "zhangsan", "张三", 1L, "current-digest", true, false);
    private static final AuthContext LISI = new AuthContext(
            11L, "lisi", "李四", 1L, "lisi-digest", true, false);

    private MutableClock clock;
    private InMemoryCredentialRepository credentialRepository;
    private InMemoryIdempotencyRecordRepository idempotencyRecordRepository;
    private RecordingSessionInvalidationApi sessionInvalidationApi;
    private CapturingAuditWriter auditWriter;
    private PasswordChangeService service;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(BASE_INSTANT, ZONE);
        idempotencyRecordRepository = new InMemoryIdempotencyRecordRepository();
        sessionInvalidationApi = new RecordingSessionInvalidationApi(1);
        auditWriter = new CapturingAuditWriter();
        Credential credential = new Credential(
                5L, ZHANGSAN.userId(), OLD_HASH, now().minusDays(1), 2, null, true, 3);
        credentialRepository = new InMemoryCredentialRepository(credential);
        service = buildService(credentialRepository, idempotencyRecordRepository);
    }

    @Test
    void changeOwnPasswordSuccessUpdatesCredentialInvalidatesOtherSessionsAndAuditsSafely() {
        IdempotencyResult<Void> result = service.changeOwnPassword(
                ZHANGSAN, "127.0.0.1", OLD_PASSWORD, NEW_PASSWORD, NEW_PASSWORD, "IDEM-PWD-UNIT-01");

        assertThat(result.replay()).isFalse();
        Credential updated = credentialRepository.current();
        assertThat(updated.passwordHash()).isEqualTo("HASH:" + NEW_PASSWORD);
        assertThat(updated.passwordChangedTime()).isEqualTo(now());
        assertThat(updated.passwordChangeRequired()).isFalse();
        assertThat(updated.failedAttemptCount()).isZero();
        assertThat(updated.lockUntilTime()).isNull();
        assertThat(updated.version()).isEqualTo(4);
        assertThat(sessionInvalidationApi.calls()).hasSize(1);
        assertThat(sessionInvalidationApi.calls().get(0))
                .isEqualTo("10:current-digest");
        assertThat(auditWriter.operationLogs()).hasSize(1);
        OperationLogCommand audit = auditWriter.operationLogs().get(0);
        assertThat(audit.moduleType()).isEqualTo(AuditConstants.MODULE_AUTH);
        assertThat(audit.operationType()).isEqualTo(AuditConstants.OPERATION_CHANGE_PASSWORD);
        assertThat(audit.targetType()).isEqualTo(AuditConstants.TARGET_USER);
        assertThat(audit.resultStatus()).isEqualTo(AuditConstants.RESULT_SUCCESS);
        assertThat(audit.extraInfo()).isEqualTo("{\"sessionsInvalidated\":1}");
        assertThat(audit.changeBefore()).isEmpty();
        assertThat(audit.changeAfter()).isEmpty();
        assertThat(audit.failureReason()).isEmpty();
        assertNoPasswordSecrets(audit);
    }

    @Test
    void changeOwnPasswordRejectsWrongOldPasswordWith110011AndKeepsCredential() {
        Credential before = credentialRepository.current();

        assertThatThrownBy(() -> service.changeOwnPassword(
                ZHANGSAN, "127.0.0.1", "Wrong1234", NEW_PASSWORD, NEW_PASSWORD, "IDEM-PWD-UNIT-02"))
                .isInstanceOfSatisfying(PasswordChangeOperationException.class, exception -> {
                    assertThat(exception.getCode()).isEqualTo(110011);
                    assertThat(exception.getMessage()).isEqualTo("原密码不正确");
                    assertThat(exception.getHttpStatus()).isEqualTo(400);
                });

        assertThat(credentialRepository.current()).isEqualTo(before);
        assertThat(sessionInvalidationApi.calls()).isEmpty();
        assertThat(auditWriter.operationLogs()).hasSize(1);
        assertFailureAudit(auditWriter.operationLogs().get(0), "原密码不正确");
    }

    @Test
    void changeOwnPasswordRejectsMismatchedConfirmPasswordWith110012AndKeepsCredential() {
        Credential before = credentialRepository.current();

        assertThatThrownBy(() -> service.changeOwnPassword(
                ZHANGSAN, "127.0.0.1", OLD_PASSWORD, NEW_PASSWORD, "Other5678", "IDEM-PWD-UNIT-03"))
                .isInstanceOfSatisfying(PasswordChangeOperationException.class, exception -> {
                    assertThat(exception.getCode()).isEqualTo(110012);
                    assertThat(exception.getMessage()).isEqualTo("两次输入的新密码不一致");
                    assertThat(exception.getHttpStatus()).isEqualTo(400);
                });

        assertThat(credentialRepository.current()).isEqualTo(before);
        assertThat(sessionInvalidationApi.calls()).isEmpty();
        assertFailureAudit(auditWriter.operationLogs().get(0), "两次输入的新密码不一致");
    }

    @Test
    void changeOwnPasswordRejectsWeakNewPasswordWith110010AndKeepsCredential() {
        Credential before = credentialRepository.current();

        assertThatThrownBy(() -> service.changeOwnPassword(
                ZHANGSAN, "127.0.0.1", OLD_PASSWORD, "abcdefgh", "abcdefgh", "IDEM-PWD-UNIT-04"))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getErrorCode()).isEqualTo(ApiErrorCode.AUTH_PASSWORD_CATEGORY_INSUFFICIENT);
                    assertThat(exception.getMessage()).isEqualTo("密码字符类别数量不足");
                });

        assertThat(credentialRepository.current()).isEqualTo(before);
        assertThat(sessionInvalidationApi.calls()).isEmpty();
        assertFailureAudit(auditWriter.operationLogs().get(0), "密码字符类别数量不足");
    }

    @Test
    void changeOwnPasswordSameKeyReplaysWithoutChangingCredentialOrWritingAuditAgain() {
        IdempotencyResult<Void> first = service.changeOwnPassword(
                ZHANGSAN, "127.0.0.1", OLD_PASSWORD, NEW_PASSWORD, NEW_PASSWORD, "IDEM-PWD-UNIT-05");
        Credential afterFirst = credentialRepository.current();

        IdempotencyResult<Void> replay = service.changeOwnPassword(
                ZHANGSAN, "127.0.0.1", OLD_PASSWORD, NEW_PASSWORD, NEW_PASSWORD, "IDEM-PWD-UNIT-05");

        assertThat(first.replay()).isFalse();
        assertThat(replay.replay()).isTrue();
        assertThat(replay.data()).isNull();
        assertThat(credentialRepository.current()).isEqualTo(afterFirst);
        assertThat(sessionInvalidationApi.calls()).hasSize(1);
        assertThat(auditWriter.operationLogs()).hasSize(1);
        assertThat(idempotencyRecordRepository.size()).isEqualTo(1);
    }

    @Test
    void changeOwnPasswordCrossUserSameKeyConflictWith100006AndKeepsOtherUserCredential() {
        service.changeOwnPassword(
                ZHANGSAN, "127.0.0.1", OLD_PASSWORD, NEW_PASSWORD, NEW_PASSWORD, "IDEM-PWD-UNIT-06");
        Credential lisiCredential = new Credential(
                6L, LISI.userId(), "HASH:Lisi1234", now().minusDays(1), 0, null, true, 1);
        InMemoryCredentialRepository lisiRepository = new InMemoryCredentialRepository(lisiCredential);
        PasswordChangeService lisiService = buildService(lisiRepository, idempotencyRecordRepository);

        assertThatThrownBy(() -> lisiService.changeOwnPassword(
                LISI, "127.0.0.2", "Lisi1234", NEW_PASSWORD, NEW_PASSWORD, "IDEM-PWD-UNIT-06"))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getErrorCode()).isEqualTo(ApiErrorCode.COMMON_IDEMPOTENCY_KEY_MISMATCH);
                    assertThat(exception.getMessage()).isEqualTo("幂等键对应的请求参数不一致");
                });

        assertThat(lisiRepository.current()).isEqualTo(lisiCredential);
        assertThat(idempotencyRecordRepository.size()).isEqualTo(1);
        assertFailureAudit(auditWriter.operationLogs().get(1), "幂等键对应的请求参数不一致");
    }

    @Test
    void changeOwnPasswordRejectsMissingIdempotencyKeyWith100001AndKeepsCredential() {
        Credential before = credentialRepository.current();

        assertThatThrownBy(() -> service.changeOwnPassword(
                ZHANGSAN, "127.0.0.1", OLD_PASSWORD, NEW_PASSWORD, NEW_PASSWORD, null))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getErrorCode()).isEqualTo(ApiErrorCode.COMMON_INVALID_PARAM);
                });

        assertThat(credentialRepository.current()).isEqualTo(before);
        assertThat(sessionInvalidationApi.calls()).isEmpty();
        assertFailureAudit(auditWriter.operationLogs().get(0), "请求参数不合法");
    }

    @Test
    void changeOwnPasswordOptimisticLockFailureReturns100005WithoutSideEffects() {
        Credential credential = new Credential(
                5L, ZHANGSAN.userId(), OLD_HASH, now().minusDays(1), 0, null, true, 3);
        InMemoryCredentialRepository repository = new InMemoryCredentialRepository(credential);
        repository.setRejectPasswordUpdate(true);
        PasswordChangeService rejectingService = buildService(repository, idempotencyRecordRepository);

        assertThatThrownBy(() -> rejectingService.changeOwnPassword(
                ZHANGSAN, "127.0.0.1", OLD_PASSWORD, NEW_PASSWORD, NEW_PASSWORD, "IDEM-PWD-UNIT-07"))
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.getErrorCode()).isEqualTo(ApiErrorCode.COMMON_CONFLICT));

        assertThat(repository.current()).isEqualTo(credential);
        assertThat(sessionInvalidationApi.calls()).isEmpty();
        assertFailureAudit(auditWriter.operationLogs().get(0), "资源状态冲突");
    }

    @Test
    void changeOwnPasswordUnexpectedFailureDoesNotLeakInternalMessageIntoFailureAudit() {
        Credential credential = new Credential(
                5L, ZHANGSAN.userId(), OLD_HASH, now().minusDays(1), 0, null, true, 3);
        InMemoryCredentialRepository repository = new InMemoryCredentialRepository(credential);
        repository.setFailOnPasswordUpdate(true);
        PasswordChangeService failingService = buildService(repository, idempotencyRecordRepository);

        assertThatThrownBy(() -> failingService.changeOwnPassword(
                ZHANGSAN, "127.0.0.1", OLD_PASSWORD, NEW_PASSWORD, NEW_PASSWORD, "IDEM-PWD-UNIT-08"))
                .isInstanceOf(IllegalStateException.class);

        assertThat(repository.current()).isEqualTo(credential);
        assertThat(sessionInvalidationApi.calls()).isEmpty();
        OperationLogCommand audit = auditWriter.operationLogs().get(0);
        assertFailureAudit(audit, "修改密码失败");
        assertThat(audit.failureReason()).doesNotContain("数据库连接异常").doesNotContain("internal sql detail");
    }

    private PasswordChangeService buildService(
            InMemoryCredentialRepository credentialRepository,
            InMemoryIdempotencyRecordRepository recordRepository) {
        SecurityPolicyProvider policyProvider =
                new SecurityPolicyProvider(new InMemorySecurityPolicyRepository());
        PasswordPolicyService passwordPolicyService = new PasswordPolicyService(
                policyProvider,
                raw -> "HASH:" + raw,
                (raw, hash) -> hash.equals("HASH:" + raw));
        PlatformProperties properties = new PlatformProperties();
        properties.setIdempotencyHmacSecret("unit-test-secret");
        IdempotencyService idempotencyService = new IdempotencyService(
                recordRepository,
                properties,
                new ObjectMapper(),
                clock,
                new NoOpTransactionManager());
        PasswordChangeAuditLogger auditLogger = new PasswordChangeAuditLogger(
                auditWriter, clock, new NoOpTransactionManager());
        return new PasswordChangeService(
                credentialRepository,
                passwordPolicyService,
                sessionInvalidationApi,
                idempotencyService,
                auditLogger,
                clock);
    }

    private void assertFailureAudit(OperationLogCommand audit, String expectedReason) {
        assertThat(audit.moduleType()).isEqualTo(AuditConstants.MODULE_AUTH);
        assertThat(audit.operationType()).isEqualTo(AuditConstants.OPERATION_CHANGE_PASSWORD);
        assertThat(audit.targetType()).isEqualTo(AuditConstants.TARGET_USER);
        assertThat(audit.resultStatus()).isEqualTo(AuditConstants.RESULT_FAILURE);
        assertThat(audit.failureReason()).isEqualTo(expectedReason);
        assertThat(audit.changeBefore()).isEmpty();
        assertThat(audit.changeAfter()).isEmpty();
        assertThat(audit.extraInfo()).isEmpty();
        assertNoPasswordSecrets(audit);
    }

    private void assertNoPasswordSecrets(OperationLogCommand audit) {
        String text = String.join("|",
                audit.operatorAccount(), audit.targetName(), audit.changeBefore(), audit.changeAfter(),
                audit.extraInfo(), audit.failureReason());
        assertThat(text)
                .doesNotContain(OLD_PASSWORD)
                .doesNotContain(NEW_PASSWORD)
                .doesNotContain("HASH:")
                .doesNotContainIgnoringCase("password");
    }

    private LocalDateTime now() {
        return LocalDateTime.ofInstant(clock.instant(), ZONE);
    }

    private static final class RecordingSessionInvalidationApi implements SessionInvalidationApi {
        private final int invalidatedCount;
        private final List<String> calls = new ArrayList<>();

        private RecordingSessionInvalidationApi(int invalidatedCount) {
            this.invalidatedCount = invalidatedCount;
        }

        List<String> calls() {
            return calls;
        }

        @Override
        public SessionInvalidationResult invalidateUserSessions(long userId, String excludeTokenDigest) {
            calls.add(userId + ":" + excludeTokenDigest);
            return new SessionInvalidationResult(invalidatedCount);
        }
    }
}
