package com.riccon.rbac.audit.application.export;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.riccon.rbac.audit.domain.AuditError;
import com.riccon.rbac.audit.domain.AuditOperationException;

/**
 * 审计导出参数解析单元测试：覆盖时间范围 170001、请求体/参数 100001 与枚举/时间正常映射。
 */
class AuditExportParserTest {

    @Test
    @Tag("AC-AUDIT-01-12")
    void parseOperationQueryRejectsMissingBodyAndSingleSideTimeRange() {
        assertAuditError(() -> AuditExportParser.parseOperationQuery(null), AuditError.INVALID_PARAM);
        assertAuditError(() -> AuditExportParser.parseOperationQuery(
                new OperationLogExportCriteria("2026-12-02T00:00:00+08:00", null, null, null, null, null)),
                AuditError.TIME_RANGE_INVALID);
        assertAuditError(() -> AuditExportParser.parseLoginQuery(
                new LoginLogExportCriteria(null, "2026-12-02T00:00:00+08:00", null, null, null, null)),
                AuditError.TIME_RANGE_INVALID);
    }

    @Test
    @Tag("AC-AUDIT-01-12")
    void parseOperationQueryRejectsReversedEqualAndOver366DaysRange() {
        assertAuditError(() -> AuditExportParser.parseOperationQuery(
                new OperationLogExportCriteria(
                        "2026-12-02T10:00:00+08:00", "2026-12-02T10:00:00+08:00", null, null, null, null)),
                AuditError.TIME_RANGE_INVALID);
        assertAuditError(() -> AuditExportParser.parseOperationQuery(
                new OperationLogExportCriteria(
                        "2026-12-03T00:00:00+08:00", "2026-12-02T00:00:00+08:00", null, null, null, null)),
                AuditError.TIME_RANGE_INVALID);
        assertAuditError(() -> AuditExportParser.parseOperationQuery(
                new OperationLogExportCriteria(
                        "2026-01-01T00:00:00+08:00", "2027-01-02T00:00:01+08:00", null, null, null, null)),
                AuditError.TIME_RANGE_INVALID);
    }

    @Test
    @Tag("AC-AUDIT-01-12")
    void parseOperationQueryAllowsExactly366DaysAndMapsEnums() {
        OperationLogExportQuery query = AuditExportParser.parseOperationQuery(
                new OperationLogExportCriteria(
                        "2026-01-01T00:00:00+08:00", "2027-01-02T00:00:00+08:00",
                        " admin ", "USER", "EXPORT", "SUCCESS"));

        assertThat(query.startTime()).isEqualTo(LocalDateTime.of(2026, 1, 1, 0, 0));
        assertThat(query.endTime()).isEqualTo(LocalDateTime.of(2027, 1, 2, 0, 0));
        assertThat(query.operatorAccount()).isEqualTo("admin");
        assertThat(query.moduleType()).isEqualTo(2);
        assertThat(query.operationType()).isEqualTo(13);
        assertThat(query.resultStatus()).isEqualTo(1);
    }

    @Test
    @Tag("AC-AUDIT-01-12")
    void parseLoginQueryMapsEnumsAndRejectsInvalidValues() {
        LoginLogExportQuery query = AuditExportParser.parseLoginQuery(
                new LoginLogExportCriteria(null, null, "zhangsan", "10.0.0.1", "FAILURE", "LOGIN_FAILURE"));

        assertThat(query.startTime()).isNull();
        assertThat(query.endTime()).isNull();
        assertThat(query.loginAccount()).isEqualTo("zhangsan");
        assertThat(query.sourceIp()).isEqualTo("10.0.0.1");
        assertThat(query.resultStatus()).isEqualTo(2);
        assertThat(query.eventType()).isEqualTo(2);

        assertAuditError(() -> AuditExportParser.parseLoginQuery(
                new LoginLogExportCriteria("bad-time", null, null, null, null, null)),
                AuditError.INVALID_PARAM);
        assertAuditError(() -> AuditExportParser.parseLoginQuery(
                new LoginLogExportCriteria(null, null, "x".repeat(65), null, null, null)),
                AuditError.INVALID_PARAM);
        assertAuditError(() -> AuditExportParser.parseLoginQuery(
                new LoginLogExportCriteria(null, null, null, null, "UNKNOWN", null)),
                AuditError.INVALID_PARAM);
        assertAuditError(() -> AuditExportParser.parseOperationQuery(
                new OperationLogExportCriteria(null, null, null, "UNKNOWN", null, null)),
                AuditError.INVALID_PARAM);
    }

    private void assertAuditError(Runnable action, AuditError expected) {
        assertThatThrownBy(action::run)
                .isInstanceOf(AuditOperationException.class)
                .satisfies(error -> {
                    AuditOperationException exception = (AuditOperationException) error;
                    assertThat(exception.getCode()).isEqualTo(expected.getCode());
                    assertThat(exception.getHttpStatus()).isEqualTo(expected.getHttpStatus());
                    assertThat(exception.getMessage()).isEqualTo(expected.getMessage());
                });
    }
}
