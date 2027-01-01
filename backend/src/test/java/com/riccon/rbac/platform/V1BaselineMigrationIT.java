package com.riccon.rbac.platform;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/**
 * V1 基线迁移集成测试：校验表清单、字符集排序规则、唯一索引与动态审计分区覆盖。
 */
class V1BaselineMigrationIT extends AbstractIntegrationTest {

    private static final List<String> BUSINESS_TABLES = List.of(
            "auth_credential",
            "auth_session",
            "auth_security_policy",
            "user_account",
            "user_role",
            "user_init_marker",
            "role_info",
            "role_menu",
            "role_data_scope_dept",
            "menu_node",
            "dept_node",
            "config_dict_type",
            "config_dict_item",
            "config_param",
            "audit_operation_log",
            "audit_login_log",
            "platform_idempotency_record");
    private static final List<String> AUDIT_TABLES = List.of("audit_operation_log", "audit_login_log");
    private static final DateTimeFormatter BOUND_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Test
    void baselineMigrationCreatesSeventeenBusinessTablesAndFlywayHistory() {
        List<String> tables = jdbcTemplate.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE table_schema = DATABASE() "
                        + "AND table_type = 'BASE TABLE' ORDER BY table_name",
                String.class);

        assertThat(tables).containsExactlyInAnyOrderElementsOf(expectedAllTables());
        assertThat(tables).hasSize(18);
    }

    @Test
    void allBusinessTablesUseInnoDbUtf8mb4DesignCollationWithoutForeignKeys() {
        List<Map<String, Object>> tableRows = jdbcTemplate.queryForList(
                "SELECT table_name, engine, table_collation FROM information_schema.tables "
                        + "WHERE table_schema = DATABASE() AND table_name <> 'flyway_schema_history'");
        int foreignKeyCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.table_constraints "
                        + "WHERE table_schema = DATABASE() AND constraint_type = 'FOREIGN KEY'",
                Integer.class);

        assertThat(tableRows).hasSize(17);
        assertThat(tableRows).allSatisfy(row -> {
            assertThat(String.valueOf(row.get("engine"))).isEqualToIgnoringCase("InnoDB");
            assertThat(String.valueOf(row.get("table_collation"))).isEqualTo("utf8mb4_0900_as_cs");
        });
        assertThat(foreignKeyCount).isZero();
    }

    @Test
    void uniqueIndexesAndPartitionedPrimaryKeysMatchBaseline() {
        assertThat(indexColumns("auth_credential", "uk_auth_credential_user_id")).containsExactly("user_id");
        assertThat(indexColumns("auth_session", "uk_auth_session_token_digest")).containsExactly("token_digest");
        assertThat(indexColumns("user_account", "uk_user_account_login_account_delete_token"))
                .containsExactly("login_account", "delete_token");
        assertThat(indexColumns("role_info", "uk_role_info_role_code_delete_token"))
                .containsExactly("role_code", "delete_token");
        assertThat(indexColumns("platform_idempotency_record",
                "uk_platform_idempotency_record_interface_code_idempotency_key"))
                .containsExactly("interface_code", "idempotency_key");
        assertThat(indexColumns("audit_operation_log", "PRIMARY")).containsExactly("id", "operate_time");
        assertThat(indexColumns("audit_login_log", "PRIMARY")).containsExactly("id", "operate_time");
    }

    @Test
    void auditTablesHaveDynamicMonthlyPartitionsCoveringCurrentAndNextMonth() {
        YearMonth currentMonth = YearMonth.now(ZONE_ID);
        for (String table : AUDIT_TABLES) {
            List<Map<String, Object>> partitions = jdbcTemplate.queryForList(
                    "SELECT partition_name, partition_description FROM information_schema.partitions "
                            + "WHERE table_schema = DATABASE() AND table_name = ? AND partition_name IS NOT NULL "
                            + "ORDER BY partition_ordinal_position",
                    table);
            List<LocalDateTime> upperBounds = new ArrayList<>();
            for (Map<String, Object> partition : partitions) {
                String description = String.valueOf(partition.get("partition_description"));
                assertThat(description).doesNotContainIgnoringCase("MAXVALUE");
                upperBounds.add(parseBound(description));
            }
            assertThat(partitions).as(table + " 在线分区数").hasSize(10);
            assertThat(upperBounds).as(table + " 当前月覆盖")
                    .anyMatch(bound -> !bound.isBefore(currentMonth.plusMonths(1).atDay(1).atStartOfDay()));
            assertThat(upperBounds).as(table + " 下一月覆盖")
                    .anyMatch(bound -> !bound.isBefore(currentMonth.plusMonths(2).atDay(1).atStartOfDay()));
            long bufferMonths = upperBounds.stream()
                    .filter(bound -> bound.isAfter(currentMonth.plusMonths(2).atDay(1).atStartOfDay()))
                    .count();
            assertThat(bufferMonths).as(table + " 剩余缓冲分区数").isEqualTo(2L);
        }
    }

    private List<String> expectedAllTables() {
        List<String> all = new ArrayList<>(BUSINESS_TABLES);
        all.add("flyway_schema_history");
        return all;
    }

    private List<String> indexColumns(String tableName, String indexName) {
        return jdbcTemplate.queryForList(
                "SELECT column_name FROM information_schema.statistics "
                        + "WHERE table_schema = DATABASE() AND table_name = ? AND index_name = ? "
                        + "ORDER BY seq_in_index",
                String.class, tableName, indexName);
    }

    private LocalDateTime parseBound(String description) {
        String cleaned = description.replace("'", "").trim();
        int dotIndex = cleaned.indexOf('.');
        if (dotIndex > 0) {
            cleaned = cleaned.substring(0, dotIndex);
        }
        assertThat(LocalDate.parse(cleaned.substring(0, 10))).isNotNull();
        return LocalDateTime.parse(cleaned, BOUND_FORMATTER);
    }
}
