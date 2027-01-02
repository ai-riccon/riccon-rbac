package com.riccon.rbac.audit.application.query;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.riccon.rbac.audit.domain.AuditLoginLog;
import com.riccon.rbac.audit.domain.AuditLoginLogRepository;

import tools.jackson.databind.ObjectMapper;

/**
 * 登录日志查询服务单元测试：封顶总数、游标与空页分支。
 */
class LoginLogQueryServiceTest {

    private final AuditLoginLogRepository repository = mock(AuditLoginLogRepository.class);
    private final LoginLogQueryService service = new LoginLogQueryService(
            repository, new AuditLogViewAssembler(new AuditSnapshotMasker(new ObjectMapper())));

    @Test
    void listLoginLogsCapsTotalAndReturnsNextCursorWhenMoreRowsExist() {
        when(repository.countCapped(any())).thenReturn(10001L);
        when(repository.findPage(any())).thenReturn(List.of(row(900L, "11:00:00"), row(800L, "10:00:00")));
        LoginLogQuery query = new LoginLogQuery(
                null, null, null, null, null, null, 1, 0, null, null, false);

        LoginLogPageView view = service.listLoginLogs(query);

        assertThat(view.total()).isEqualTo(10001);
        assertThat(view.totalCapped()).isTrue();
        assertThat(view.list()).hasSize(1);
        assertThat(view.list().get(0).loginAccount()).isEqualTo("z***n");
        assertThat(view.nextCursor()).isNotBlank();
    }

    @Test
    void listLoginLogsReturnsEmptyPageWithoutCursor() {
        when(repository.countCapped(any())).thenReturn(0L);
        when(repository.findPage(any())).thenReturn(List.of());
        LoginLogQuery query = new LoginLogQuery(
                null, null, null, null, null, null, 20, 0, null, null, false);

        LoginLogPageView view = service.listLoginLogs(query);

        assertThat(view.total()).isZero();
        assertThat(view.totalCapped()).isFalse();
        assertThat(view.list()).isEmpty();
        assertThat(view.nextCursor()).isNull();
    }

    private AuditLoginLog row(long id, String time) {
        return new AuditLoginLog(id, LocalDateTime.parse("2026-12-02T" + time), "zhangsan",
                1, "10.0.0.1", 1, "", 0L, "");
    }
}
