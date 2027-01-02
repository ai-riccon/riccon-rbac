package com.riccon.rbac.audit.application.export;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.mock.web.MockHttpServletResponse;

import com.riccon.rbac.audit.application.query.AuditLogViewAssembler;
import com.riccon.rbac.audit.application.query.AuditSnapshotMasker;
import com.riccon.rbac.audit.domain.AuditLoginLogRepository;
import com.riccon.rbac.audit.domain.AuditOperationLog;
import com.riccon.rbac.audit.domain.AuditOperationLogFilter;
import com.riccon.rbac.audit.domain.AuditOperationLogRepository;
import com.riccon.rbac.platform.MutableClock;

import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.ObjectMapper;

/**
 * 审计导出流式写出单元测试：验证分批游标、语句超时传参、查询超时/空批次/末批超时、
 * 客户端中断包装与响应头。
 */
class AuditExportStreamerTest {

    private static final MutableClock CLOCK = new MutableClock(
            java.time.Instant.parse("2027-01-01T02:00:00Z"), java.time.ZoneId.of("Asia/Shanghai"));

    @Test
    @Tag("AC-AUDIT-01-12")
    void streamWritesHeaderAndBatchesWithCompositeCursor() throws Exception {
        AuditOperationLogRepository operationRepository = mock(AuditOperationLogRepository.class);
        AuditLoginLogRepository loginRepository = mock(AuditLoginLogRepository.class);
        List<AuditOperationLog> firstBatch = operationLogs(200);
        List<AuditOperationLog> secondBatch = List.of(operationLog(201));
        when(operationRepository.findExportBatch(any(AuditOperationLogFilter.class), eq(300)))
                .thenReturn(firstBatch)
                .thenReturn(secondBatch);
        AuditExportStreamer streamer = newStreamer(operationRepository, loginRepository, CLOCK);
        MockHttpServletResponse response = new MockHttpServletResponse();

        streamer.streamOperationLogs(new OperationLogExportQuery(null, null, null, null, null, null), response);

        verify(operationRepository, times(2)).findExportBatch(any(AuditOperationLogFilter.class), eq(300));
        assertThat(response.getContentType()).containsIgnoringCase("text/csv");
        assertThat(response.getHeader("Content-Disposition"))
                .isEqualTo("attachment; filename=\"operation-logs.csv\"");
        String body = response.getContentAsString();
        assertThat(body.lines().count()).isEqualTo(202);
        assertThat(body).startsWith(AuditExportCsvFormatter.header(AuditExportType.OPERATION_LOG));
        assertThat(body).contains("2026-12-02T08:00:00+08:00,1,admin,10.0.0.4,USER,CREATE,USER,200,张三,SUCCESS");
        assertThat(body).contains("2026-12-02T08:00:00+08:00,1,admin,10.0.0.4,USER,CREATE,USER,201,张三,SUCCESS");
        assertThat(body).doesNotContain("logId");
    }

    @Test
    @Tag("AC-AUDIT-01-12")
    void streamAbortsWithTimeoutAfterDeadlineExceeded() throws Exception {
        AuditOperationLogRepository operationRepository = mock(AuditOperationLogRepository.class);
        AuditLoginLogRepository loginRepository = mock(AuditLoginLogRepository.class);
        MutableClock clock = new MutableClock(
                java.time.Instant.parse("2027-01-01T02:00:00Z"), java.time.ZoneId.of("Asia/Shanghai"));
        when(operationRepository.findExportBatch(any(AuditOperationLogFilter.class), anyInt()))
                .thenAnswer(invocation -> {
                    clock.advance(Duration.ofSeconds(301));
                    return operationLogs(200);
                });
        AuditExportStreamer streamer = newStreamer(operationRepository, loginRepository, clock);
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThatThrownBy(() -> streamer.streamOperationLogs(
                new OperationLogExportQuery(null, null, null, null, null, null), response))
                .isInstanceOf(AuditExportAbortedException.class)
                .hasMessageContaining("超时");
        assertThat(response.getHeader("Content-Type")).containsIgnoringCase("text/csv");
        assertThat(response.getContentAsString()).isEqualTo(
                AuditExportCsvFormatter.header(AuditExportType.OPERATION_LOG) + "\r\n");
    }

    @Test
    @Tag("AC-AUDIT-01-12")
    void streamAbortsAsTimeoutWhenEmptyBatchCrossesDeadline() {
        AuditOperationLogRepository operationRepository = mock(AuditOperationLogRepository.class);
        AuditLoginLogRepository loginRepository = mock(AuditLoginLogRepository.class);
        MutableClock clock = new MutableClock(
                java.time.Instant.parse("2027-01-01T02:00:00Z"), java.time.ZoneId.of("Asia/Shanghai"));
        when(operationRepository.findExportBatch(any(AuditOperationLogFilter.class), anyInt()))
                .thenAnswer(invocation -> {
                    clock.advance(Duration.ofSeconds(301));
                    return List.of();
                });
        AuditExportStreamer streamer = newStreamer(operationRepository, loginRepository, clock);
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThatThrownBy(() -> streamer.streamOperationLogs(
                new OperationLogExportQuery(null, null, null, null, null, null), response))
                .isInstanceOf(AuditExportAbortedException.class)
                .hasMessageContaining("超时");
        verify(operationRepository, times(1)).findExportBatch(any(AuditOperationLogFilter.class), anyInt());
    }

    @Test
    @Tag("AC-AUDIT-01-12")
    void streamAbortsAsTimeoutWhenLastBatchCrossesDeadline() {
        AuditOperationLogRepository operationRepository = mock(AuditOperationLogRepository.class);
        AuditLoginLogRepository loginRepository = mock(AuditLoginLogRepository.class);
        MutableClock clock = new MutableClock(
                java.time.Instant.parse("2027-01-01T02:00:00Z"), java.time.ZoneId.of("Asia/Shanghai"));
        when(operationRepository.findExportBatch(any(AuditOperationLogFilter.class), anyInt()))
                .thenAnswer(invocation -> {
                    clock.advance(Duration.ofSeconds(301));
                    return List.of(operationLog(1));
                });
        AuditExportStreamer streamer = newStreamer(operationRepository, loginRepository, clock);
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThatThrownBy(() -> streamer.streamOperationLogs(
                new OperationLogExportQuery(null, null, null, null, null, null), response))
                .isInstanceOf(AuditExportAbortedException.class)
                .hasMessageContaining("超时");
        verify(operationRepository, times(1)).findExportBatch(any(AuditOperationLogFilter.class), anyInt());
    }

    @Test
    @Tag("AC-AUDIT-01-12")
    void streamMapsQueryTimeoutExceptionToExportTimeout() throws Exception {
        AuditOperationLogRepository operationRepository = mock(AuditOperationLogRepository.class);
        AuditLoginLogRepository loginRepository = mock(AuditLoginLogRepository.class);
        when(operationRepository.findExportBatch(any(AuditOperationLogFilter.class), eq(300)))
                .thenThrow(new QueryTimeoutException("statement cancelled by query timeout"));
        AuditExportStreamer streamer = newStreamer(operationRepository, loginRepository, CLOCK);
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThatThrownBy(() -> streamer.streamOperationLogs(
                new OperationLogExportQuery(null, null, null, null, null, null), response))
                .isInstanceOf(AuditExportAbortedException.class)
                .hasMessageContaining("超时");
        verify(operationRepository).findExportBatch(any(AuditOperationLogFilter.class), eq(300));
    }

    @Test
    @Tag("AC-AUDIT-01-12")
    void streamWrapsWriterFailureAsClientAbort() throws Exception {
        AuditOperationLogRepository operationRepository = mock(AuditOperationLogRepository.class);
        AuditLoginLogRepository loginRepository = mock(AuditLoginLogRepository.class);
        AuditExportStreamer streamer = newStreamer(operationRepository, loginRepository, CLOCK);
        HttpServletResponse response = mock(HttpServletResponse.class);
        when(response.getWriter()).thenThrow(new IOException("Broken pipe"));

        assertThatThrownBy(() -> streamer.streamLoginLogs(
                new LoginLogExportQuery(null, null, null, null, null, null), response))
                .isInstanceOf(AuditExportAbortedException.class)
                .hasMessageContaining("客户端中断");
        verify(response).setHeader("Content-Disposition", "attachment; filename=\"login-logs.csv\"");
        verify(operationRepository, never()).findExportBatch(any(), anyInt());
    }

    private AuditExportStreamer newStreamer(
            AuditOperationLogRepository operationRepository,
            AuditLoginLogRepository loginRepository,
            Clock clock) {
        AuditSnapshotMasker masker = new AuditSnapshotMasker(new ObjectMapper());
        AuditLogViewAssembler assembler = new AuditLogViewAssembler(masker);
        return new AuditExportStreamer(operationRepository, loginRepository, assembler, clock);
    }

    private List<AuditOperationLog> operationLogs(int count) {
        List<AuditOperationLog> logs = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            logs.add(operationLog(i));
        }
        return logs;
    }

    private AuditOperationLog operationLog(long id) {
        return new AuditOperationLog(
                id, LocalDateTime.of(2026, 12, 2, 8, 0), 1L, "admin", "10.0.0.4",
                2, 1, 1, String.valueOf(id), "张三", 1, "", "", "", "");
    }
}
