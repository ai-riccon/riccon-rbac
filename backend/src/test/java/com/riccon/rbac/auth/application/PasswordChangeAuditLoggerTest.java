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
import com.riccon.rbac.platform.domain.AuthContext;

/**
 * 修改本人密码操作审计记录器单元测试：成功审计无密码值，失败审计独立事务重试 3 次且不抛出。
 */
@ExtendWith(MockitoExtension.class)
class PasswordChangeAuditLoggerTest {

    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2027-01-01T02:00:00Z"), ZoneId.of("Asia/Shanghai"));
    private static final AuthContext OPERATOR =
            new AuthContext(7L, "zhangsan", "张三", 1L, "digest", false, false);

    @Mock
    private AuditWriter auditWriter;

    @Mock
    private PlatformTransactionManager transactionManager;

    private PasswordChangeAuditLogger logger;

    @BeforeEach
    void setUp() {
        logger = new PasswordChangeAuditLogger(auditWriter, CLOCK, transactionManager);
    }

    @Test
    @Tag("AC-AUTH-02-13")
    void recordSuccessWritesChangePasswordAuditWithoutPasswordValues() {
        logger.recordSuccess(OPERATOR, "127.0.0.1", 2);

        ArgumentCaptor<OperationLogCommand> captor = ArgumentCaptor.forClass(OperationLogCommand.class);
        verify(auditWriter).writeOperationLog(captor.capture());
        verifyNoInteractions(transactionManager);
        OperationLogCommand command = captor.getValue();
        assertThat(command.moduleType()).isEqualTo(AuditConstants.MODULE_AUTH);
        assertThat(command.operationType()).isEqualTo(AuditConstants.OPERATION_CHANGE_PASSWORD);
        assertThat(command.targetType()).isEqualTo(AuditConstants.TARGET_USER);
        assertThat(command.targetId()).isEqualTo("7");
        assertThat(command.resultStatus()).isEqualTo(AuditConstants.RESULT_SUCCESS);
        assertThat(command.extraInfo()).isEqualTo("{\"sessionsInvalidated\":2}");
        assertThat(command.changeBefore()).isEmpty();
        assertThat(command.changeAfter()).isEmpty();
        assertThat(command.failureReason()).isEmpty();
        assertThat(command.operatorId()).isEqualTo(7L);
        assertThat(command.operatorAccount()).isEqualTo("zhangsan");
        assertThat(command.sourceIp()).isEqualTo("127.0.0.1");
    }

    @Test
    @Tag("AC-AUTH-02-14")
    void recordFailureRetriesThreeTimesWithIndependentTransactionsAndNoSnapshots() {
        when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(new SimpleTransactionStatus());
        doThrow(new RuntimeException("first fail"))
                .doThrow(new RuntimeException("second fail"))
                .doNothing()
                .when(auditWriter).writeOperationLog(any(OperationLogCommand.class));

        logger.recordFailure(OPERATOR, "127.0.0.1", "原密码不正确");

        ArgumentCaptor<OperationLogCommand> captor = ArgumentCaptor.forClass(OperationLogCommand.class);
        verify(auditWriter, times(3)).writeOperationLog(captor.capture());
        verify(transactionManager, times(3)).getTransaction(any(TransactionDefinition.class));
        OperationLogCommand command = captor.getValue();
        assertThat(command.moduleType()).isEqualTo(AuditConstants.MODULE_AUTH);
        assertThat(command.operationType()).isEqualTo(AuditConstants.OPERATION_CHANGE_PASSWORD);
        assertThat(command.targetType()).isEqualTo(AuditConstants.TARGET_USER);
        assertThat(command.resultStatus()).isEqualTo(AuditConstants.RESULT_FAILURE);
        assertThat(command.failureReason()).isEqualTo("原密码不正确");
        assertThat(command.changeBefore()).isEmpty();
        assertThat(command.changeAfter()).isEmpty();
        assertThat(command.extraInfo()).isEmpty();
    }

    @Test
    @Tag("AC-AUTH-02-14")
    void recordFailureDoesNotThrowWhenAllRetriesFail() {
        when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(new SimpleTransactionStatus());
        doThrow(new RuntimeException("db down"))
                .when(auditWriter).writeOperationLog(any(OperationLogCommand.class));

        assertThatCode(() -> logger.recordFailure(OPERATOR, "127.0.0.1", "资源状态冲突"))
                .doesNotThrowAnyException();

        verify(auditWriter, times(3)).writeOperationLog(any(OperationLogCommand.class));
    }
}
