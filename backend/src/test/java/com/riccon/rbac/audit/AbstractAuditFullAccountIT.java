package com.riccon.rbac.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.reset;

import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import com.riccon.rbac.audit.api.OperationLogCommand;
import com.riccon.rbac.audit.application.writer.AuditWriterImpl;
import com.riccon.rbac.platform.AbstractIntegrationTest.HttpResult;

import tools.jackson.databind.JsonNode;

/**
 * 完整账号查看集成测试公共用例：覆盖 AC-AUDIT-01-17 的成功留痕、无权限拒绝审计与 100008 失败关闭。
 */
abstract class AbstractAuditFullAccountIT extends AbstractAuditQueryIT {

    @MockitoSpyBean
    private AuditWriterImpl auditWriterSpy;

    @BeforeEach
    void resetAuditSpy() {
        reset(auditWriterSpy);
    }

    @Test
    @Tag("AC-AUDIT-01-17")
    void sensitiveAdminViewsFullAuditAccountAndAuditsSuccess() {
        long operationLogId = 2000000000000000300L;
        long loginLogId = 2000000000000000400L;
        seedOperationLog(operationLogId, "2026-12-02T11:00:00", "admin", "10.0.0.4",
                2, 1, 1, "101", "张三", 1, "", "", "", "");
        seedLoginLog(loginLogId, "2026-12-02T09:00:00", "zhangsan", 4, "10.0.0.3", 1, "", 9L, "admin");
        String secAdmin = loginSensitiveAdmin("secadmin", PERM_AUDIT_QUERY);

        HttpResult operationResult = viewFullAccounts(secAdmin,
                fullAccountBody("OPERATION_LOG", String.valueOf(operationLogId), "2026-12-02T11:00:00+08:00"));
        assertThat(operationResult.status()).as(operationResult.rawBody()).isEqualTo(200);
        assertThat(operationResult.body().path("code").asInt()).isZero();
        JsonNode opData = operationResult.body().path("data");
        assertThat(opData.path("logType").asText()).isEqualTo("OPERATION_LOG");
        assertThat(opData.path("logId").asText()).isEqualTo(String.valueOf(operationLogId));
        assertThat(opData.path("operatorAccount").asText()).isEqualTo("admin");
        assertThat(opData.path("loginAccount").isNull()).isTrue();

        HttpResult loginResult = viewFullAccounts(secAdmin,
                fullAccountBody("LOGIN_LOG", String.valueOf(loginLogId), "2026-12-02T09:00:00+08:00"));
        assertThat(loginResult.status()).as(loginResult.rawBody()).isEqualTo(200);
        assertThat(loginResult.body().path("code").asInt()).isZero();
        JsonNode loginData = loginResult.body().path("data");
        assertThat(loginData.path("logType").asText()).isEqualTo("LOGIN_LOG");
        assertThat(loginData.path("logId").asText()).isEqualTo(String.valueOf(loginLogId));
        assertThat(loginData.path("loginAccount").asText()).isEqualTo("zhangsan");
        assertThat(loginData.path("operatorAccount").asText()).isEqualTo("admin");

        HttpResult audits = getOperationLogs(secAdmin,
                "moduleType=AUDIT&operationType=VIEW_FULL_INFO&resultStatus=SUCCESS&pageSize=20");
        assertThat(audits.status()).isEqualTo(200);
        JsonNode auditData = audits.body().path("data");
        assertThat(auditData.path("total").asInt()).isEqualTo(2);
        for (JsonNode item : auditData.path("list")) {
            assertThat(item.path("operationType").asText()).isEqualTo("VIEW_FULL_INFO");
            assertThat(item.path("targetType").asText()).isEqualTo("AUDIT_LOG");
            assertThat(item.path("resultStatus").asText()).isEqualTo("SUCCESS");
            assertThat(item.path("operatorAccount").asText()).isEqualTo("s***n");
            assertThat(item.path("sourceIp").asText()).isNotBlank();
            assertThat(item.path("operateTime").asText()).isNotBlank();
        }
        assertThat(auditData.path("list").get(0).path("targetId").asText())
                .isEqualTo(String.valueOf(loginLogId));
        assertThat(auditData.path("list").get(1).path("targetId").asText())
                .isEqualTo(String.valueOf(operationLogId));
    }

    @Test
    @Tag("AC-AUDIT-01-17")
    void adminWithoutSensitivePermissionViewFullAuditAccountForbiddenAndAudited() {
        long operationLogId = 2000000000000000500L;
        seedOperationLog(operationLogId, "2026-12-02T11:00:00", "admin", "10.0.0.4",
                2, 1, 1, "101", "张三", 1, "", "", "", "");
        String normalAdmin = loginAuditAdmin("normaladmin", PERM_AUDIT_QUERY);

        HttpResult result = viewFullAccounts(normalAdmin,
                fullAccountBody("OPERATION_LOG", String.valueOf(operationLogId), "2026-12-02T11:00:00+08:00"));

        assertError(result, 403, 100003, "无操作权限");
        assertThat(result.rawBody()).doesNotContain("admin", "zhangsan");
        HttpResult audits = getOperationLogs(normalAdmin,
                "moduleType=AUDIT&operationType=VIEW_FULL_INFO&resultStatus=FAILURE&pageSize=20");
        assertThat(audits.status()).isEqualTo(200);
        JsonNode data = audits.body().path("data");
        assertThat(data.path("total").asInt()).isEqualTo(1);
        JsonNode item = data.path("list").get(0);
        assertThat(item.path("moduleType").asText()).isEqualTo("AUDIT");
        assertThat(item.path("operationType").asText()).isEqualTo("VIEW_FULL_INFO");
        assertThat(item.path("targetType").asText()).isEqualTo("AUDIT_LOG");
        assertThat(item.path("targetId").asText()).isEqualTo(String.valueOf(operationLogId));
        assertThat(item.path("resultStatus").asText()).isEqualTo("FAILURE");
        assertThat(item.path("failureReason").asText()).contains("无权限");
        assertThat(item.path("operatorAccount").asText()).isEqualTo("n***n");
    }

    @Test
    @Tag("AC-AUDIT-01-17")
    void fullAuditAccountAuditWriteFailureReturns100008NoData(CapturedOutput output) {
        long loginLogId = 2000000000000000600L;
        seedLoginLog(loginLogId, "2026-12-02T09:00:00", "zhangsan", 4, "10.0.0.3", 1, "", 9L, "admin");
        String secAdmin = loginSensitiveAdmin("secadmin", PERM_AUDIT_QUERY);
        AtomicInteger attempts = new AtomicInteger();
        doAnswer(invocation -> {
            OperationLogCommand command = invocation.getArgument(0);
            if (command.operationType() == 12) {
                attempts.incrementAndGet();
                throw new IllegalStateException("audit database unavailable");
            }
            return invocation.callRealMethod();
        }).when(auditWriterSpy).writeOperationLog(any(OperationLogCommand.class));

        HttpResult result = viewFullAccounts(secAdmin,
                fullAccountBody("LOGIN_LOG", String.valueOf(loginLogId), "2026-12-02T09:00:00+08:00"));

        assertError(result, 500, 100008, "操作审计记录写入失败，操作未完成");
        assertThat(result.rawBody()).doesNotContain("zhangsan", "admin", "loginAccount", "operatorAccount");
        assertThat(attempts.get()).isEqualTo(4);
        assertThat(output.getAll()).contains("P1-ALERT");
    }

    @Test
    @Tag("AC-AUDIT-01-17")
    void rejectedFullAccountAuditWriteFailureStillReturns403(CapturedOutput output) {
        long operationLogId = 2000000000000000700L;
        seedOperationLog(operationLogId, "2026-12-02T11:00:00", "admin", "10.0.0.4",
                2, 1, 1, "101", "张三", 1, "", "", "", "");
        String normalAdmin = loginAuditAdmin("normaladmin", PERM_AUDIT_QUERY);
        AtomicInteger attempts = new AtomicInteger();
        doAnswer(invocation -> {
            attempts.incrementAndGet();
            throw new IllegalStateException("audit database unavailable");
        }).when(auditWriterSpy).writeOperationLog(any(OperationLogCommand.class));

        HttpResult result = viewFullAccounts(normalAdmin,
                fullAccountBody("OPERATION_LOG", String.valueOf(operationLogId), "2026-12-02T11:00:00+08:00"));

        assertError(result, 403, 100003, "无操作权限");
        assertThat(result.rawBody()).doesNotContain("admin", "zhangsan");
        assertThat(attempts.get()).isEqualTo(4);
        assertThat(output.getAll()).contains("P1-ALERT");
    }
}
