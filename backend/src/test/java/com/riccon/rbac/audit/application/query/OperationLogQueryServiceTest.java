package com.riccon.rbac.audit.application.query;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.riccon.rbac.audit.domain.AuditOperationLog;
import com.riccon.rbac.audit.domain.AuditOperationLogRepository;

import tools.jackson.databind.ObjectMapper;

/**
 * 操作审计查询服务单元测试：封顶总数、更多记录游标与空页分支。
 */
class OperationLogQueryServiceTest {

    private final AuditOperationLogRepository repository = mock(AuditOperationLogRepository.class);
    private final OperationLogQueryService service = new OperationLogQueryService(
            repository, new AuditLogViewAssembler(new AuditSnapshotMasker(new ObjectMapper())));

    @Test
    void listOperationLogsCapsTotalAndReturnsNextCursorWhenMoreRowsExist() {
        when(repository.countCapped(any())).thenReturn(10001L);
        when(repository.findPage(any())).thenReturn(List.of(row(200L, "11:00:00"), row(100L, "10:00:00")));
        OperationLogQuery query = new OperationLogQuery(
                null, null, null, null, null, null, 1, 0, null, null, false);

        OperationLogPageView view = service.listOperationLogs(query);

        assertThat(view.total()).isEqualTo(10001);
        assertThat(view.totalCapped()).isTrue();
        assertThat(view.list()).hasSize(1);
        assertThat(view.list().get(0).logId()).isEqualTo("200");
        assertThat(view.nextCursor()).isNotBlank();
    }

    @Test
    void listOperationLogsReturnsEmptyPageWithoutCursor() {
        when(repository.countCapped(any())).thenReturn(0L);
        when(repository.findPage(any())).thenReturn(List.of());
        OperationLogQuery query = new OperationLogQuery(
                null, null, null, null, null, null, 20, 0, null, null, false);

        OperationLogPageView view = service.listOperationLogs(query);

        assertThat(view.total()).isZero();
        assertThat(view.totalCapped()).isFalse();
        assertThat(view.list()).isEmpty();
        assertThat(view.nextCursor()).isNull();
    }

    private AuditOperationLog row(long id, String time) {
        return new AuditOperationLog(id, LocalDateTime.parse("2026-12-02T" + time), 1L, "admin", "10.0.0.4",
                2, 1, 1, "101", "张三", 1, "", "", "", "");
    }
}
