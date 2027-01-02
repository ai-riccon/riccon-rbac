package com.riccon.rbac.audit.application.export;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.riccon.rbac.audit.domain.AuditLoginLog;
import com.riccon.rbac.audit.domain.AuditOperationLog;

/**
 * 审计导出 CSV 格式化单元测试：验证表头、完整账号保留与逗号/引号/换行转义。
 */
class AuditExportCsvFormatterTest {

    @Test
    @Tag("AC-AUDIT-01-12")
    void headersMatchContractColumns() {
        assertThat(AuditExportCsvFormatter.header(AuditExportType.OPERATION_LOG)).isEqualTo(
                "operateTime,operatorId,operatorAccount,sourceIp,moduleType,operationType,targetType,targetId,"
                        + "targetName,resultStatus,changeBefore,changeAfter,extraInfo,failureReason");
        assertThat(AuditExportCsvFormatter.header(AuditExportType.LOGIN_LOG)).isEqualTo(
                "operateTime,loginAccount,eventType,sourceIp,resultStatus,failureReason,operatorId,operatorAccount");
    }

    @Test
    @Tag("AC-AUDIT-01-12")
    void operationRowRetainsFullAccountAndEscapesCsvSpecialCharacters() {
        AuditOperationLog log = new AuditOperationLog(
                9001L, LocalDateTime.of(2026, 12, 2, 8, 0), 1L, "admin", "10.0.0.4",
                2, 13, 9, "101", "张,三\"快照\"", 1,
                "{\"note\":\"line1\nline2\"}", "{\"after\":true}", "", "");

        String row = AuditExportCsvFormatter.operationRow(log, "2026-12-02T08:00:00+08:00");

        assertThat(row).startsWith("2026-12-02T08:00:00+08:00,1,admin,10.0.0.4,USER,EXPORT,AUDIT_LOG,101,");
        assertThat(row).contains("\"张,三\"\"快照\"\"\"");
        assertThat(row).contains("\"{\"\"note\"\":\"\"line1\nline2\"\"}\"");
        assertThat(row).doesNotContain("a***n");
        assertThat(row).doesNotStartWith("9001,");
        assertThat(AuditExportCsvFormatter.header(AuditExportType.OPERATION_LOG).split(",", -1)).hasSize(14);
        assertThat(AuditExportCsvFormatter.header(AuditExportType.LOGIN_LOG).split(",", -1)).hasSize(8);
    }

    @Test
    @Tag("AC-AUDIT-01-12")
    void loginRowRetainsFullLoginAndOperatorAccounts() {
        AuditLoginLog log = new AuditLoginLog(
                9002L, LocalDateTime.of(2026, 12, 2, 9, 0), "zhangsan", 4, "10.0.0.3",
                1, "", 7L, "admin");

        String row = AuditExportCsvFormatter.loginRow(log, "2026-12-02T09:00:00+08:00");

        assertThat(row).isEqualTo("2026-12-02T09:00:00+08:00,zhangsan,FORCE_LOGOUT,10.0.0.3,SUCCESS,,7,admin");
        assertThat(AuditExportCsvFormatter.escape(null)).isEmpty();
        assertThat(AuditExportCsvFormatter.escape("plain")).isEqualTo("plain");
    }
}
