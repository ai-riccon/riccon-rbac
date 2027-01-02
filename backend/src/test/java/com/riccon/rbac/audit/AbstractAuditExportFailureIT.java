package com.riccon.rbac.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.reset;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import com.riccon.rbac.audit.api.OperationLogCommand;
import com.riccon.rbac.audit.application.writer.AuditWriterImpl;
import com.riccon.rbac.audit.domain.AuditOperationLogFilter;
import com.riccon.rbac.audit.infra.AuditOperationLogRepositoryImpl;
import com.riccon.rbac.platform.AbstractIntegrationTest.HttpResult;
import com.riccon.rbac.platform.MutableClock;

import tools.jackson.databind.JsonNode;

/**
 * 审计日志导出异常与并发集成测试：覆盖 AC-AUDIT-01-12 的并发上限 170004、开始留痕失败 170003
 * 与流超时/中断追加失败审计并释放连接。
 */
@ExtendWith(OutputCaptureExtension.class)
abstract class AbstractAuditExportFailureIT extends AbstractAuditExportIT {

    @MockitoSpyBean
    private AuditOperationLogRepositoryImpl operationLogRepositorySpy;

    @Autowired
    private AuditWriterImpl auditWriter;

    @Autowired
    private MutableClock mutableClock;

    @BeforeEach
    void resetRepositorySpy() {
        reset(operationLogRepositorySpy);
    }

    @Test
    @Tag("AC-AUDIT-01-12")
    void auditExportConcurrencyLimitReturns170004() throws Exception {
        seedOperationLog(2600000000000000001L, "2026-12-02T08:00:00", "admin", "10.0.0.4",
                2, 1, 1, "101", "张三", 1, "", "", "", "");
        String firstUser = loginExportAdmin("exportuser1");
        List<String> otherUsers = new ArrayList<>();
        for (int i = 2; i <= 12; i++) {
            otherUsers.add(loginExportAdmin("exportuser" + i));
        }
        CountDownLatch enteredFirst = new CountDownLatch(1);
        CountDownLatch gateFirst = new CountDownLatch(1);
        doAnswer(invocation -> {
            enteredFirst.countDown();
            gateFirst.await(15, TimeUnit.SECONDS);
            return invocation.callRealMethod();
        }).when(operationLogRepositorySpy).findExportBatch(any(AuditOperationLogFilter.class), anyInt());

        ThreadPoolExecutor executor = newExportExecutor(12);
        try {
            Future<RawResponse> first = executor.submit(() -> exportOperationLogs(firstUser, Map.of()));
            assertThat(enteredFirst.await(15, TimeUnit.SECONDS)).isTrue();
            RawResponse sameUserSecond = exportLoginLogs(firstUser, Map.of());
            assertRawError(sameUserSecond, 429, 170004, "导出并发超限，请稍后重试");
            assertNoCsvAttachment(sameUserSecond);
            gateFirst.countDown();
            RawResponse firstResponse = first.get(20, TimeUnit.SECONDS);
            assertThat(firstResponse.status()).as(firstResponse.body()).isEqualTo(200);
            assertThat(firstResponse.header("Content-Type")).containsIgnoringCase("text/csv");
        } finally {
            gateFirst.countDown();
            shutdown(executor);
        }

        CountDownLatch enteredGlobal = new CountDownLatch(10);
        CountDownLatch gateGlobal = new CountDownLatch(10);
        doAnswer(invocation -> {
            enteredGlobal.countDown();
            gateGlobal.await(15, TimeUnit.SECONDS);
            return invocation.callRealMethod();
        }).when(operationLogRepositorySpy).findExportBatch(any(AuditOperationLogFilter.class), anyInt());

        ThreadPoolExecutor globalExecutor = newExportExecutor(11);
        try {
            List<Future<RawResponse>> exports = new ArrayList<>();
            for (int i = 0; i < 10; i++) {
                String token = otherUsers.get(i);
                exports.add(globalExecutor.submit(() -> exportOperationLogs(token, Map.of())));
            }
            assertThat(enteredGlobal.await(15, TimeUnit.SECONDS)).isTrue();
            RawResponse eleventh = exportOperationLogs(otherUsers.get(10), Map.of());
            assertRawError(eleventh, 429, 170004, "导出并发超限，请稍后重试");
            assertNoCsvAttachment(eleventh);
            gateGlobal.countDown();
            for (Future<RawResponse> export : exports) {
                RawResponse response = export.get(20, TimeUnit.SECONDS);
                assertThat(response.status()).as(response.body()).isEqualTo(200);
                assertThat(response.header("Content-Type")).containsIgnoringCase("text/csv");
            }
        } finally {
            gateGlobal.countDown();
            shutdown(globalExecutor);
        }
    }

    @Test
    @Tag("AC-AUDIT-01-12")
    void exportAuditWriteFailureReturns170003NoStream(CapturedOutput output) {
        seedOperationLog(2700000000000000001L, "2026-12-02T08:00:00", "admin", "10.0.0.4",
                2, 1, 1, "101", "张三", 1, "", "", "", "");
        String admin = loginExportAdmin("admin");
        AtomicInteger attempts = new AtomicInteger();
        doAnswer(invocation -> {
            OperationLogCommand command = invocation.getArgument(0);
            if (command.operationType() == 13) {
                attempts.incrementAndGet();
                throw new IllegalStateException("audit database unavailable");
            }
            return invocation.callRealMethod();
        }).when(auditWriter).writeOperationLog(any(OperationLogCommand.class));

        RawResponse response = exportOperationLogs(admin, Map.of());

        assertRawError(response, 500, 170003, "导出失败");
        assertNoCsvAttachment(response);
        assertThat(attempts.get()).isEqualTo(4);
        assertThat(output.getAll()).contains("P1-ALERT");
    }

    @Test
    @Tag("AC-AUDIT-01-12")
    void exportStreamAbortReleasesConnectionAndAppendsFailureAudit(CapturedOutput output) {
        for (int i = 0; i < 205; i++) {
            String time = String.format("2026-12-01T%02d:%02d:00", i / 60, i % 60);
            seedOperationLog(2800000000000000000L + i, time, "admin", "10.0.0.4",
                    2, 1, 1, String.valueOf(i), "用户" + i, 1, "", "", "", "");
        }
        String admin = loginExportAdmin("admin");
        int baseline = activeConnections();
        AtomicInteger capturedQueryTimeout = new AtomicInteger();
        doAnswer(invocation -> {
            capturedQueryTimeout.set(invocation.getArgument(1, Integer.class));
            mutableClock.advance(java.time.Duration.ofSeconds(301));
            return invocation.callRealMethod();
        }).when(operationLogRepositorySpy).findExportBatch(any(AuditOperationLogFilter.class), anyInt());

        RawResponse response = exportOperationLogs(admin, Map.of());

        assertThat(response.status()).as(response.body()).isEqualTo(200);
        assertThat(response.header("Content-Type")).containsIgnoringCase("text/csv");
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

    private ThreadPoolExecutor newExportExecutor(int threads) {
        return new ThreadPoolExecutor(
                threads, threads, 0L, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(20),
                runnable -> new Thread(runnable, "audit-export-it"),
                new ThreadPoolExecutor.AbortPolicy());
    }

    private void shutdown(ThreadPoolExecutor executor) {
        executor.shutdownNow();
        try {
            executor.awaitTermination(5, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }
}
