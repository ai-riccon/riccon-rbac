package com.riccon.rbac.dept.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;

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
import com.riccon.rbac.dept.domain.DeptNode;
import com.riccon.rbac.platform.domain.AuthContext;

import tools.jackson.databind.ObjectMapper;

/**
 * 部门操作审计记录器单元测试：成功审计走调用方事务，失败审计独立事务最多重试 3 次且不抛出。
 */
@ExtendWith(MockitoExtension.class)
class DeptAuditLoggerTest {

    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2027-01-01T02:00:00Z"), ZoneId.of("Asia/Shanghai"));
    private static final AuthContext OPERATOR = new AuthContext(7L, "admin", "管理员", 1L, "digest");

    @Mock
    private AuditWriter auditWriter;

    @Mock
    private PlatformTransactionManager transactionManager;

    private DeptAuditLogger logger;

    @BeforeEach
    void setUp() {
        logger = new DeptAuditLogger(auditWriter, CLOCK, new ObjectMapper(), transactionManager);
    }

    @Test
    @Tag("AC-DEPT-01-02")
    void recordSuccessWritesSuccessAuditWithSnapshotsAndModuleDept() {
        DeptNode node = new DeptNode(5L, 1L, "部门A", 2, "备注A", false, 0,
                LocalDateTime.of(2027, 1, 1, 10, 0));

        logger.recordSuccess(
                OPERATOR, "127.0.0.1", AuditConstants.OPERATION_CREATE, 5L, "部门A",
                Map.of(), logger.snapshot(node));

        ArgumentCaptor<OperationLogCommand> captor = ArgumentCaptor.forClass(OperationLogCommand.class);
        verify(auditWriter).writeOperationLog(captor.capture());
        verifyNoInteractions(transactionManager);
        OperationLogCommand command = captor.getValue();
        assertThat(command.moduleType()).isEqualTo(5);
        assertThat(command.operationType()).isEqualTo(AuditConstants.OPERATION_CREATE);
        assertThat(command.targetType()).isEqualTo(AuditConstants.TARGET_DEPT);
        assertThat(command.targetId()).isEqualTo("5");
        assertThat(command.targetName()).isEqualTo("部门A");
        assertThat(command.resultStatus()).isEqualTo(AuditConstants.RESULT_SUCCESS);
        assertThat(command.changeBefore()).isEmpty();
        assertThat(command.changeAfter())
                .contains("\"deptId\":\"5\"", "\"parentId\":\"1\"", "\"deptName\":\"部门A\"",
                        "\"displayOrder\":2", "\"remark\":\"备注A\"");
        assertThat(command.operatorId()).isEqualTo(7L);
        assertThat(command.sourceIp()).isEqualTo("127.0.0.1");
    }

    @Test
    @Tag("AC-DEPT-01-03")
    void recordFailureRetriesThreeTimesWithIndependentTransactionsAndWritesLastAttempt() {
        when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(new SimpleTransactionStatus());
        doThrow(new RuntimeException("first fail"))
                .doThrow(new RuntimeException("second fail"))
                .doNothing()
                .when(auditWriter).writeOperationLog(any(OperationLogCommand.class));

        logger.recordFailure(
                OPERATOR, "127.0.0.1", AuditConstants.OPERATION_DELETE, "5", "部门A", "根部门不可删除");

        ArgumentCaptor<OperationLogCommand> captor = ArgumentCaptor.forClass(OperationLogCommand.class);
        verify(auditWriter, times(3)).writeOperationLog(captor.capture());
        verify(transactionManager, times(3)).getTransaction(any(TransactionDefinition.class));
        OperationLogCommand command = captor.getValue();
        assertThat(command.moduleType()).isEqualTo(5);
        assertThat(command.resultStatus()).isEqualTo(AuditConstants.RESULT_FAILURE);
        assertThat(command.failureReason()).isEqualTo("根部门不可删除");
        assertThat(command.targetId()).isEqualTo("5");
    }

    @Test
    @Tag("AC-DEPT-01-03")
    void recordFailureDoesNotThrowWhenAllRetriesFail() {
        when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(new SimpleTransactionStatus());
        doThrow(new RuntimeException("db down"))
                .when(auditWriter).writeOperationLog(any(OperationLogCommand.class));

        assertThatCode(() -> logger.recordFailure(
                OPERATOR, "127.0.0.1", AuditConstants.OPERATION_CREATE, "", "部门X", "同级部门名称已存在"))
                .doesNotThrowAnyException();

        verify(auditWriter, times(3)).writeOperationLog(any(OperationLogCommand.class));
    }
}
