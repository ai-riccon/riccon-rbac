package com.riccon.rbac.audit.application.query;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.riccon.rbac.audit.domain.AuditCursor;
import com.riccon.rbac.audit.domain.AuditOperationException;

/**
 * 审计查询参数解析单元测试：默认分页、时间范围、枚举、偏移上限与游标约束。
 */
class AuditQueryParserTest {

    @Test
    void parseOperationQueryAppliesDefaultsAndPreservesSingleSidedTime() {
        OperationLogQuery query = AuditQueryParser.parseOperationLogQuery(
                "2026-12-02T00:00:00+08:00", null, " admin ", "USER", "CREATE", "SUCCESS",
                null, null, null);

        assertThat(query.startTime()).isEqualTo(LocalDateTime.of(2026, 12, 2, 0, 0));
        assertThat(query.endTime()).isNull();
        assertThat(query.operatorAccount()).isEqualTo("admin");
        assertThat(query.moduleType()).isEqualTo(2);
        assertThat(query.operationType()).isEqualTo(1);
        assertThat(query.resultStatus()).isEqualTo(1);
        assertThat(query.pageSize()).isEqualTo(20);
        assertThat(query.offset()).isZero();
        assertThat(query.cursorMode()).isFalse();
    }

    @Test
    void parseOperationQueryRejectsEqualOrReversedTimeRange() {
        assertThatThrownBy(() -> AuditQueryParser.parseOperationLogQuery(
                "2026-12-02T10:00:00+08:00", "2026-12-02T10:00:00+08:00",
                null, null, null, null, null, null, null))
                .isInstanceOfSatisfying(AuditOperationException.class,
                        exception -> assertThat(exception.getCode()).isEqualTo(170001));
        assertThatThrownBy(() -> AuditQueryParser.parseLoginLogQuery(
                "2026-12-03T00:00:00+08:00", "2026-12-02T00:00:00+08:00",
                null, null, null, null, null, null, null))
                .isInstanceOfSatisfying(AuditOperationException.class,
                        exception -> assertThat(exception.getCode()).isEqualTo(170001));
    }

    @Test
    void parseOperationQueryRejectsOffsetOverLimitWithoutCursor() {
        assertThatThrownBy(() -> AuditQueryParser.parseOperationLogQuery(
                null, null, null, null, null, null, "52", "200", null))
                .isInstanceOfSatisfying(AuditOperationException.class,
                        exception -> assertThat(exception.getCode()).isEqualTo(170002));
    }

    @Test
    void parseOperationQueryRejectsCursorWithPageNumOverOneAndInvalidCursor() {
        String cursor = AuditCursor.encode(LocalDateTime.of(2026, 12, 2, 11, 0), 100L);
        assertThatThrownBy(() -> AuditQueryParser.parseOperationLogQuery(
                null, null, null, null, null, null, "2", "20", cursor))
                .isInstanceOfSatisfying(AuditOperationException.class,
                        exception -> assertThat(exception.getCode()).isEqualTo(170002));
        assertThatThrownBy(() -> AuditQueryParser.parseLoginLogQuery(
                null, null, null, null, null, null, null, "20", "invalid-cursor"))
                .isInstanceOfSatisfying(AuditOperationException.class,
                        exception -> assertThat(exception.getCode()).isEqualTo(170002));
    }

    @Test
    void parseOperationQueryAcceptsCursorAndUsesZeroOffset() {
        String cursor = AuditCursor.encode(LocalDateTime.of(2026, 12, 2, 11, 0), 100L);
        OperationLogQuery query = AuditQueryParser.parseOperationLogQuery(
                null, null, null, null, null, null, null, "10", cursor);

        assertThat(query.cursorMode()).isTrue();
        assertThat(query.cursorTime()).isEqualTo(LocalDateTime.of(2026, 12, 2, 11, 0));
        assertThat(query.cursorId()).isEqualTo(100L);
        assertThat(query.offset()).isZero();
        assertThat(query.pageSize()).isEqualTo(10);
    }

    @Test
    void parseQueryRejectsInvalidEnumAndPageSizeWith100001() {
        assertThatThrownBy(() -> AuditQueryParser.parseOperationLogQuery(
                null, null, null, "OTHER", null, null, null, null, null))
                .isInstanceOfSatisfying(AuditOperationException.class,
                        exception -> assertThat(exception.getCode()).isEqualTo(100001));
        assertThatThrownBy(() -> AuditQueryParser.parseLoginLogQuery(
                null, null, null, null, "SUCCESS", "LOGIN_SUCCESS", "1", "201", null))
                .isInstanceOfSatisfying(AuditOperationException.class,
                        exception -> assertThat(exception.getCode()).isEqualTo(100001));
        assertThatThrownBy(() -> AuditQueryParser.parseOperationLogQuery(
                null, null, "a".repeat(65), null, null, null, "0", "20", null))
                .isInstanceOfSatisfying(AuditOperationException.class,
                        exception -> assertThat(exception.getCode()).isEqualTo(100001));
    }

    @Test
    void parseLoginQueryFillsFiltersAndTargetOffset() {
        LoginLogQuery query = AuditQueryParser.parseLoginLogQuery(
                "2026-12-02T00:00:00+08:00", "2026-12-03T00:00:00+08:00",
                " zhangsan ", "10.0.0.1", "FAILURE", "LOGIN_FAILURE", "2", "10", null);

        assertThat(query.loginAccount()).isEqualTo("zhangsan");
        assertThat(query.sourceIp()).isEqualTo("10.0.0.1");
        assertThat(query.resultStatus()).isEqualTo(2);
        assertThat(query.eventType()).isEqualTo(2);
        assertThat(query.pageSize()).isEqualTo(10);
        assertThat(query.offset()).isEqualTo(10);
        assertThat(query.cursorMode()).isFalse();
    }
}
