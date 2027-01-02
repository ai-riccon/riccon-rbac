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
import com.riccon.rbac.audit.domain.AuditLoginLog;
import com.riccon.rbac.audit.domain.AuditLoginLogFilter;
import com.riccon.rbac.audit.domain.AuditLoginLogRepository;
import com.riccon.rbac.audit.domain.AuditOperationLogRepository;
import com.riccon.rbac.platform.MutableClock;

import tools.jackson.databind.ObjectMapper;

/**
 * 登录日志导出流式写出单元测试：覆盖 (operateTime, id) 复合游标分批、300 秒查询超时传参、
 * 查询前后 deadline 复核、空批次与短末批跨过时限、QueryTimeoutException 映射导出超时。
 */
class AuditExportStreamerLoginTest {

    private static final MutableClock CLOCK = new MutableClock(
            java.time.Instant.parse("2027-01-01T02:00:00Z"), java.time.ZoneId.of("Asia/Shanghai"));

    @Test
    @Tag("AC-AUDIT-01-12")
    void streamLoginLogsWritesHeaderAndBatchesWithCompositeCursor() throws Exception {
        AuditOperationLogRepository operationRepository = mock(AuditOperationLogRepository.class);
        AuditLoginLogRepository loginRepository = mock(AuditLoginLogRepository.class);
        List<AuditLoginLog> firstBatch = loginLogs(200);
        List<AuditLoginLog> secondBatch = List.of(loginLog(201));
        when(loginRepository.findExportBatch(any(AuditLoginLogFilter.class), eq(300)))
                .thenReturn(firstBatch)
                .thenReturn(secondBatch);
        AuditExportStreamer streamer = newStreamer(operationRepository, loginRepository, CLOCK);
        MockHttpServletResponse response = new MockHttpServletResponse();

        streamer.streamLoginLogs(new LoginLogExportQuery(null, null, null, null, null, null), response);

        verify(loginRepository, times(2)).findExportBatch(any(AuditLoginLogFilter.class), eq(300));
        verify(operationRepository, never()).findExportBatch(any(), anyInt());
        assertThat(response.getContentType()).containsIgnoringCase("text/csv");
        assertThat(response.getHeader("Content-Disposition"))
                .isEqualTo("attachment; filename=\"login-logs.csv\"");
        String body = response.getContentAsString();
        assertThat(body.lines().count()).isEqualTo(202);
        assertThat(body).startsWith(AuditExportCsvFormatter.header(AuditExportType.LOGIN_LOG));
        assertThat(body).contains("2026-12-02T08:00:00+08:00,zhangsan,LOGIN_SUCCESS,10.0.0.4,SUCCESS,,0,");
        assertThat(body).doesNotContain("logId");
    }

    @Test
    @Tag("AC-AUDIT-01-12")
    void streamLoginLogsAbortsWithTimeoutAfterDeadlineExceeded() throws Exception {
        AuditOperationLogRepository operationRepository = mock(AuditOperationLogRepository.class);
        AuditLoginLogRepository loginRepository = mock(AuditLoginLogRepository.class);
        MutableClock clock = new MutableClock(
                java.time.Instant.parse("2027-01-01T02:00:00Z"), java.time.ZoneId.of("Asia/Shanghai"));
        when(loginRepository.findExportBatch(any(AuditLoginLogFilter.class), anyInt()))
                .thenAnswer(invocation -> {
                    clock.advance(Duration.ofSeconds(301));
                    return loginLogs(200);
                });
        AuditExportStreamer streamer = newStreamer(operationRepository, loginRepository, clock);
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThatThrownBy(() -> streamer.streamLoginLogs(
                new LoginLogExportQuery(null, null, null, null, null, null), response))
                .isInstanceOf(AuditExportAbortedException.class)
                .hasMessageContaining("超时");
        assertThat(response.getHeader("Content-Type")).containsIgnoringCase("text/csv");
        assertThat(response.getContentAsString()).isEqualTo(
                AuditExportCsvFormatter.header(AuditExportType.LOGIN_LOG) + "\r\n");
    }

    @Test
    @Tag("AC-AUDIT-01-12")
    void streamLoginLogsAbortsAsTimeoutWhenEmptyBatchCrossesDeadline() {
        AuditOperationLogRepository operationRepository = mock(AuditOperationLogRepository.class);
        AuditLoginLogRepository loginRepository = mock(AuditLoginLogRepository.class);
        MutableClock clock = new MutableClock(
                java.time.Instant.parse("2027-01-01T02:00:00Z"), java.time.ZoneId.of("Asia/Shanghai"));
        when(loginRepository.findExportBatch(any(AuditLoginLogFilter.class), anyInt()))
                .thenAnswer(invocation -> {
                    clock.advance(Duration.ofSeconds(301));
                    return List.of();
                });
        AuditExportStreamer streamer = newStreamer(operationRepository, loginRepository, clock);
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThatThrownBy(() -> streamer.streamLoginLogs(
                new LoginLogExportQuery(null, null, null, null, null, null), response))
                .isInstanceOf(AuditExportAbortedException.class)
                .hasMessageContaining("超时");
        verify(loginRepository, times(1)).findExportBatch(any(AuditLoginLogFilter.class), anyInt());
    }

    @Test
    @Tag("AC-AUDIT-01-12")
    void streamLoginLogsAbortsAsTimeoutWhenLastBatchCrossesDeadline() {
        AuditOperationLogRepository operationRepository = mock(AuditOperationLogRepository.class);
        AuditLoginLogRepository loginRepository = mock(AuditLoginLogRepository.class);
        MutableClock clock = new MutableClock(
                java.time.Instant.parse("2027-01-01T02:00:00Z"), java.time.ZoneId.of("Asia/Shanghai"));
        when(loginRepository.findExportBatch(any(AuditLoginLogFilter.class), anyInt()))
                .thenAnswer(invocation -> {
                    clock.advance(Duration.ofSeconds(301));
                    return List.of(loginLog(1));
                });
        AuditExportStreamer streamer = newStreamer(operationRepository, loginRepository, clock);
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThatThrownBy(() -> streamer.streamLoginLogs(
                new LoginLogExportQuery(null, null, null, null, null, null), response))
                .isInstanceOf(AuditExportAbortedException.class)
                .hasMessageContaining("超时");
        verify(loginRepository, times(1)).findExportBatch(any(AuditLoginLogFilter.class), anyInt());
    }

    @Test
    @Tag("AC-AUDIT-01-12")
    void streamLoginLogsMapsQueryTimeoutExceptionToExportTimeout() throws Exception {
        AuditOperationLogRepository operationRepository = mock(AuditOperationLogRepository.class);
        AuditLoginLogRepository loginRepository = mock(AuditLoginLogRepository.class);
        when(loginRepository.findExportBatch(any(AuditLoginLogFilter.class), eq(300)))
                .thenThrow(new QueryTimeoutException("statement cancelled by query timeout"));
        AuditExportStreamer streamer = newStreamer(operationRepository, loginRepository, CLOCK);
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThatThrownBy(() -> streamer.streamLoginLogs(
                new LoginLogExportQuery(null, null, null, null, null, null), response))
                .isInstanceOf(AuditExportAbortedException.class)
                .hasMessageContaining("超时");
        verify(loginRepository).findExportBatch(any(AuditLoginLogFilter.class), eq(300));
    }

    private AuditExportStreamer newStreamer(
            AuditOperationLogRepository operationRepository,
            AuditLoginLogRepository loginRepository,
            Clock clock) {
        AuditSnapshotMasker masker = new AuditSnapshotMasker(new ObjectMapper());
        AuditLogViewAssembler assembler = new AuditLogViewAssembler(masker);
        return new AuditExportStreamer(operationRepository, loginRepository, assembler, clock);
    }

    private List<AuditLoginLog> loginLogs(int count) {
        List<AuditLoginLog> logs = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            logs.add(loginLog(i));
        }
        return logs;
    }

    private AuditLoginLog loginLog(long id) {
        return new AuditLoginLog(
                id, LocalDateTime.of(2026, 12, 2, 8, 0), "zhangsan",
                1, "10.0.0.4", 1, "", 0L, "");
    }
}
