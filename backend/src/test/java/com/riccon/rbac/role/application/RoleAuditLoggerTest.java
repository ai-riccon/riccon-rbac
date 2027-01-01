package com.riccon.rbac.role.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;

import com.riccon.rbac.audit.api.AuditConstants;
import com.riccon.rbac.audit.api.AuditWriter;
import com.riccon.rbac.audit.api.OperationLogCommand;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.role.domain.Role;

import tools.jackson.databind.ObjectMapper;

/**
 * 角色审计记录器单元测试：验证模块/对象类型、成功审计随事务、失败审计独立事务重试与快照序列化。
 */
class RoleAuditLoggerTest {

    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2027-01-01T02:00:00Z"), ZoneId.of("Asia/Shanghai"));

    private AuditWriter auditWriter;
    private PlatformTransactionManager transactionManager;
    private RoleAuditLogger auditLogger;
    private AuthContext operator;

    @BeforeEach
    void setUp() {
        auditWriter = mock(AuditWriter.class);
        transactionManager = mock(PlatformTransactionManager.class);
        when(transactionManager.getTransaction(any())).thenReturn(mock(TransactionStatus.class));
        auditLogger = new RoleAuditLogger(auditWriter, CLOCK, new ObjectMapper(), transactionManager);
        operator = new AuthContext(9L, "admin", "管理员", 1L, "digest");
    }

    @Test
    @Tag("AC-ROLE-01-02")
    void recordSuccessUsesRoleModuleTargetAndSerializesSnapshots() {
        Role role = new Role(3L, "审计管理员", "AUDITOR", com.riccon.rbac.role.domain.RoleEnableStatus.ENABLED,
                com.riccon.rbac.role.domain.DataScopeType.SELF, "说明", false, 0, LocalDateTime.now(CLOCK));

        auditLogger.recordSuccess(
                operator, "127.0.0.1", AuditConstants.OPERATION_CREATE, 3L, "审计管理员",
                Map.of(), auditLogger.snapshot(role));

        ArgumentCaptor<OperationLogCommand> captor = ArgumentCaptor.forClass(OperationLogCommand.class);
        verify(auditWriter).writeOperationLog(captor.capture());
        OperationLogCommand command = captor.getValue();
        assertThat(command.operateTime()).isEqualTo(LocalDateTime.of(2027, 1, 1, 10, 0));
        assertThat(command.operatorId()).isEqualTo(9L);
        assertThat(command.operatorAccount()).isEqualTo("admin");
        assertThat(command.sourceIp()).isEqualTo("127.0.0.1");
        assertThat(command.moduleType()).isEqualTo(3);
        assertThat(command.operationType()).isEqualTo(AuditConstants.OPERATION_CREATE);
        assertThat(command.targetType()).isEqualTo(AuditConstants.TARGET_ROLE);
        assertThat(command.targetId()).isEqualTo("3");
        assertThat(command.targetName()).isEqualTo("审计管理员");
        assertThat(command.resultStatus()).isEqualTo(AuditConstants.RESULT_SUCCESS);
        assertThat(command.changeBefore()).isEqualTo("{}");
        assertThat(command.changeAfter()).contains("\"roleCode\":\"AUDITOR\"", "\"dataScopeType\":\"SELF\"");
        assertThat(command.failureReason()).isEmpty();
    }

    @Test
    @Tag("AC-ROLE-01-03")
    void recordFailureRetriesThreeTimesAndDoesNotThrow() {
        reset(auditWriter);
        doThrow(new IllegalStateException("audit down")).when(auditWriter).writeOperationLog(any());

        assertThatCode(() -> auditLogger.recordFailure(
                operator, "127.0.0.1", AuditConstants.OPERATION_CREATE, "", "测试角色", "角色编码已存在"))
                .doesNotThrowAnyException();

        ArgumentCaptor<OperationLogCommand> captor = ArgumentCaptor.forClass(OperationLogCommand.class);
        verify(auditWriter, times(3)).writeOperationLog(captor.capture());
        OperationLogCommand command = captor.getValue();
        assertThat(command.moduleType()).isEqualTo(3);
        assertThat(command.targetType()).isEqualTo(AuditConstants.TARGET_ROLE);
        assertThat(command.resultStatus()).isEqualTo(AuditConstants.RESULT_FAILURE);
        assertThat(command.failureReason()).isEqualTo("角色编码已存在");
        assertThat(command.changeBefore()).isEqualTo("{}");
        assertThat(command.changeAfter()).isEqualTo("{}");
    }

    @Test
    @Tag("AC-ROLE-01-04")
    void recordFailureStopsRetryingAfterSuccess() {
        reset(auditWriter);
        AtomicInteger attempts = new AtomicInteger();
        org.mockito.Mockito.doAnswer(invocation -> {
            if (attempts.incrementAndGet() == 1) {
                throw new IllegalStateException("transient");
            }
            return null;
        }).when(auditWriter).writeOperationLog(any());

        auditLogger.recordFailure(
                operator, "127.0.0.1", AuditConstants.OPERATION_UPDATE, "5", "运营", "冲突");

        verify(auditWriter, times(2)).writeOperationLog(any());
    }
}
