package com.riccon.rbac.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import com.riccon.rbac.audit.api.OperationLogCommand;
import com.riccon.rbac.audit.application.writer.AuditWriterImpl;

/**
 * 安全策略审计故障注入集成测试：成功审计写入失败时业务事务整体回滚，失败审计独立事务重试后记录 P1-ALERT。
 */
@ExtendWith(OutputCaptureExtension.class)
class AuthPolicyAuditIT extends AbstractAuthPolicyIntegrationTest {

    @MockitoSpyBean
    private AuditWriterImpl auditWriter;

    @BeforeEach
    void resetAuditFault() {
        reset(auditWriter);
    }

    @Test
    @Tag("AC-AUTH-02-01")
    void successAuditFailureRollsBackPolicyAndIdempotencyRowsAndLogsP1Alert(CapturedOutput output) {
        doThrow(new IllegalStateException("simulated audit outage"))
                .when(auditWriter)
                .writeOperationLog(any(OperationLogCommand.class));
        String token = loginWithPermissions("admin", PERMISSION_VIEW, PERMISSION_UPDATE);

        HttpResult result = putSecurityPolicy(token, policyBody(10, 24, 3, 60, 20, 4, 3, 4, 10, 0),
                "IDEM-POL-AUDIT-01");

        assertThat(result.status()).isEqualTo(500);
        assertThat(result.body().path("code").asInt()).isEqualTo(100500);
        assertThat(result.body().path("message").asText()).isEqualTo("系统内部错误");
        assertThat(result.body().path("data").isNull()).isTrue();
        assertThat(policyRowCount()).isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM platform_idempotency_record", Integer.class))
                .isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM audit_operation_log", Integer.class))
                .isZero();
        assertThat(output.getOut()).contains("P1-ALERT");
    }
}
