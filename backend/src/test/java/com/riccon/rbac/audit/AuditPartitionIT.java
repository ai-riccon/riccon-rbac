package com.riccon.rbac.audit;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.riccon.rbac.platform.AbstractIntegrationTest;

/**
 * 审计日志表分区与索引基线验证：确认两张日志表具备 10 个动态月度 RANGE 分区与 (id, operate_time) 复合主键。
 */
class AuditPartitionIT extends AbstractIntegrationTest {

    @Test
    @Tag("AC-AUDIT-01-11")
    void auditTablesHaveTenMonthlyPartitionsCoveringCurrentMonth() {
        YearMonth current = YearMonth.now(ZONE_ID);
        for (String table : List.of("audit_operation_log", "audit_login_log")) {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT partition_name, partition_description FROM information_schema.partitions "
                            + "WHERE table_schema = DATABASE() AND table_name = ? AND partition_name IS NOT NULL "
                            + "ORDER BY partition_ordinal_position",
                    table);
            assertThat(rows).as(table).hasSize(10);
            String description = String.valueOf(rows.get(rows.size() - 1).get("partition_description"));
            assertThat(description).doesNotContainIgnoringCase("MAXVALUE");
            String dateText = description.replace("'", "").trim().substring(0, 10);
            assertThat(LocalDate.parse(dateText))
                    .isAfterOrEqualTo(current.plusMonths(1).atDay(1));
        }
    }

    @Test
    @Tag("AC-AUDIT-01-11")
    void auditTablesUseCompositePrimaryKeyWithOperateTime() {
        for (String table : List.of("audit_operation_log", "audit_login_log")) {
            List<String> columns = jdbcTemplate.queryForList(
                    "SELECT column_name FROM information_schema.statistics "
                            + "WHERE table_schema = DATABASE() AND table_name = ? AND index_name = 'PRIMARY' "
                            + "ORDER BY seq_in_index",
                    String.class, table);
            assertThat(columns).as(table).containsExactly("id", "operate_time");
        }
    }
}
