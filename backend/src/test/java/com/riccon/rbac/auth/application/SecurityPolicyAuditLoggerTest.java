package com.riccon.rbac.auth.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.SimpleTransactionStatus;

import com.riccon.rbac.audit.api.AuditConstants;
import com.riccon.rbac.audit.api.AuditWriter;
import com.riccon.rbac.audit.api.OperationLogCommand;
import com.riccon.rbac.auth.domain.SecurityPolicy;
import com.riccon.rbac.platform.domain.AuthContext;

import tools.jackson.databind.ObjectMapper;

/**
 * 安全策略操作审计记录器单元测试：成功审计随业务事务写入变更前后值，失败审计独立事务重试 3 次且不记录变更前后值。
 */
@ExtendWith(MockitoExtension.class)
class SecurityPolicyAuditLoggerTest {

    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2027-01-01T02:00:00Z"), ZoneId.of("Asia/Shanghai"));
    private static final AuthContext OPERATOR = new AuthContext(7L, "admin", "管理员", 1L, "digest");

    @Mock
    private AuditWriter auditWriter;

    @Mock
    private PlatformTransactionManager transactionManager;

    private SecurityPolicyAuditLogger logger;

    @BeforeEach
    void setUp() {
        logger = new SecurityPolicyAuditLogger(auditWriter, CLOCK, new ObjectMapper(), transactionManager);
    }

    @Test
    @Tag("AC-AUTH-02-01")
    void recordSuccessWritesModuleAuthSecurityPolicyAuditWithBeforeAndAfterValues() {
        SecurityPolicy before = SecurityPolicy.defaults();
        SecurityPolicy after = new SecurityPolicy(10, 24, 3, 60, 20, 4, 3, 4, 10);

        logger.recordSuccess(
                OPERATOR, "127.0.0.1", AuditConstants.OPERATION_UPDATE_SECURITY_POLICY, before, 0, after, 1);

        ArgumentCaptor<OperationLogCommand> captor = ArgumentCaptor.forClass(OperationLogCommand.class);
        verify(auditWriter).writeOperationLog(captor.capture());
        verifyNoInteractions(transactionManager);
        OperationLogCommand command = captor.getValue();
        assertThat(command.moduleType()).isEqualTo(AuditConstants.MODULE_AUTH);
        assertThat(command.operationType()).isEqualTo(AuditConstants.OPERATION_UPDATE_SECURITY_POLICY);
        assertThat(command.targetType()).isEqualTo(AuditConstants.TARGET_SECURITY_POLICY);
        assertThat(command.resultStatus()).isEqualTo(AuditConstants.RESULT_SUCCESS);
        assertThat(command.changeBefore())
                .contains("\"passwordMinLength\":8", "\"passwordMaxLength\":20", "\"loginFailThreshold\":5",
                        "\"loginLockMinutes\":15", "\"version\":0");
        assertThat(command.changeAfter())
                .contains("\"passwordMinLength\":10", "\"passwordMaxLength\":24", "\"sessionIdleMinutes\":20",
                        "\"captchaExpireMinutes\":3", "\"loginFailThreshold\":4", "\"loginLockMinutes\":10",
                        "\"version\":1");
        assertThat(command.failureReason()).isEmpty();
        assertThat(command.operatorId()).isEqualTo(7L);
        assertThat(command.operatorAccount()).isEqualTo("admin");
        assertThat(command.sourceIp()).isEqualTo("127.0.0.1");
    }

    @Test
    @Tag("AC-AUTH-02-03")
    void recordFailureRetriesThreeTimesWithIndependentTransactionsAndOmitsSnapshots() {
        when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(new SimpleTransactionStatus());
        doThrow(new RuntimeException("first fail"))
                .doThrow(new RuntimeException("second fail"))
                .doNothing()
                .when(auditWriter).writeOperationLog(any(OperationLogCommand.class));

        logger.recordFailure(
                OPERATOR, "127.0.0.1", AuditConstants.OPERATION_UPDATE_SECURITY_POLICY,
                "安全策略参数不合法：passwordExpireDays 须在 1 至 365 范围内");

        ArgumentCaptor<OperationLogCommand> captor = ArgumentCaptor.forClass(OperationLogCommand.class);
        verify(auditWriter, times(3)).writeOperationLog(captor.capture());
        verify(transactionManager, times(3)).getTransaction(any(TransactionDefinition.class));
        OperationLogCommand command = captor.getValue();
        assertThat(command.moduleType()).isEqualTo(AuditConstants.MODULE_AUTH);
        assertThat(command.operationType()).isEqualTo(AuditConstants.OPERATION_UPDATE_SECURITY_POLICY);
        assertThat(command.targetType()).isEqualTo(AuditConstants.TARGET_SECURITY_POLICY);
        assertThat(command.resultStatus()).isEqualTo(AuditConstants.RESULT_FAILURE);
        assertThat(command.failureReason()).contains("passwordExpireDays");
        assertThat(command.changeBefore()).isEmpty();
        assertThat(command.changeAfter()).isEmpty();
    }

    @Test
    @Tag("AC-AUTH-02-03")
    void recordFailureDoesNotThrowWhenAllRetriesFail() {
        when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(new SimpleTransactionStatus());
        doThrow(new RuntimeException("db down"))
                .when(auditWriter).writeOperationLog(any(OperationLogCommand.class));

        assertThatCode(() -> logger.recordFailure(
                OPERATOR, "127.0.0.1", AuditConstants.OPERATION_UPDATE_SECURITY_POLICY, "资源状态冲突"))
                .doesNotThrowAnyException();

        verify(auditWriter, times(3)).writeOperationLog(any(OperationLogCommand.class));
    }
}
