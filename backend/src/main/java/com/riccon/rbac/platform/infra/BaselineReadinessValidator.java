package com.riccon.rbac.platform.infra;

import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * 启动自检：应用启动只校验迁移版本与当前月审计分区覆盖，不自动执行 Flyway 迁移。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class BaselineReadinessValidator implements ApplicationRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(BaselineReadinessValidator.class);
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final List<String> AUDIT_TABLES = List.of("audit_operation_log", "audit_login_log");

    private final JdbcTemplate jdbcTemplate;

    public BaselineReadinessValidator(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        validateMigrationVersion();
        validateCurrentMonthPartitions();
        LOGGER.info("迁移版本与审计分区启动自检通过");
    }

    private void validateMigrationVersion() {
        Integer appliedCount;
        try {
            appliedCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM flyway_schema_history WHERE success = 1 AND version IS NOT NULL",
                    Integer.class);
        } catch (RuntimeException exception) {
            throw new IllegalStateException("缺少 Flyway 迁移元数据表或基线未执行", exception);
        }
        if (appliedCount == null || appliedCount < 1) {
            throw new IllegalStateException("未检测到已成功应用的 V1 基线迁移版本");
        }
    }

    private void validateCurrentMonthPartitions() {
        YearMonth currentMonth = YearMonth.now(BUSINESS_ZONE);
        String nextMonthBound = currentMonth.plusMonths(1).atDay(1) + " 00:00:00.000";
        for (String table : AUDIT_TABLES) {
            Integer covering = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.partitions "
                            + "WHERE table_schema = DATABASE() AND table_name = ? "
                            + "AND partition_name IS NOT NULL AND partition_description >= ?",
                    Integer.class,
                    table,
                    "'" + nextMonthBound + "'");
            if (covering == null || covering < 1) {
                throw new IllegalStateException("审计表 " + table + " 当前部署月分区未覆盖");
            }
        }
    }
}
