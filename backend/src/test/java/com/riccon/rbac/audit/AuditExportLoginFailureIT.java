package com.riccon.rbac.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.reset;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import com.riccon.rbac.audit.domain.AuditLoginLogFilter;
import com.riccon.rbac.audit.infra.AuditLoginLogRepositoryImpl;
import com.riccon.rbac.platform.AbstractIntegrationTest.HttpResult;
import com.riccon.rbac.platform.MutableClock;

import tools.jackson.databind.JsonNode;

/**
 * 登录日志导出失败与超时集成测试：覆盖 AC-AUDIT-01-12 的 300 秒查询超时传参、
 * 连接归还、追加 FAILURE 导出审计且不产生 P1-ALERT。
 */
@ExtendWith(OutputCaptureExtension.class)
class AuditExportLoginFailureIT extends AbstractAuditExportIT {

    @MockitoSpyBean
    private AuditLoginLogRepositoryImpl loginLogRepositorySpy;

    @Autowired
    private MutableClock mutableClock;

    @BeforeEach
    void resetLoginRepositorySpy() {
        reset(loginLogRepositorySpy);
    }

    @Test
    @Tag("AC-AUDIT-01-12")
    void exportLoginStreamAbortReleasesConnectionAndAppendsFailureAudit(CapturedOutput output) {
        for (int i = 0; i < 205; i++) {
            String time = String.format("2026-12-01T%02d:%02d:00", i / 60, i % 60);
            seedLoginLog(2900000000000000000L + i, time, "zhangsan", 1, "10.0.0.1", 1, "", 0, "");
        }
        String admin = loginExportAdmin("admin");
        int baseline = activeConnections();
        AtomicInteger capturedQueryTimeout = new AtomicInteger();
        doAnswer(invocation -> {
            capturedQueryTimeout.set(invocation.getArgument(1, Integer.class));
            mutableClock.advance(java.time.Duration.ofSeconds(301));
            return invocation.callRealMethod();
        }).when(loginLogRepositorySpy).findExportBatch(any(AuditLoginLogFilter.class), anyInt());

        RawResponse response = exportLoginLogs(admin, Map.of());

        assertThat(response.status()).as(response.body()).isEqualTo(200);
        assertThat(response.header("Content-Type")).containsIgnoringCase("text/csv");
        assertThat(response.header("Content-Disposition"))
                .isEqualTo("attachment; filename=\"login-logs.csv\"");
        assertThat(capturedQueryTimeout.get()).isEqualTo(300);
        assertThat(activeConnections()).isEqualTo(baseline);
        HttpResult audits = getOperationLogs(admin, "operationType=EXPORT&resultStatus=FAILURE&pageSize=20");
        assertThat(audits.status()).as(audits.rawBody()).isEqualTo(200);
        JsonNode data = audits.body().path("data");
        assertThat(data.path("total").asInt()).isEqualTo(1);
        JsonNode failure = data.path("list").get(0);
        assertThat(failure.path("operationType").asText()).isEqualTo("EXPORT");
        assertThat(failure.path("targetType").asText()).isEqualTo("AUDIT_LOG");
        assertThat(failure.path("resultStatus").asText()).isEqualTo("FAILURE");
        assertThat(failure.path("failureReason").asText()).contains("超时");
        assertThat(output.getAll()).doesNotContain("P1-ALERT");
    }

    private int activeConnections() {
        return ((com.zaxxer.hikari.HikariDataSource) jdbcTemplate.getDataSource())
                .getHikariPoolMXBean().getActiveConnections();
    }
}
