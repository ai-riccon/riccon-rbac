package db.migration;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import org.flywaydb.core.api.MigrationVersion;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

/**
 * V1 基线迁移：创建 17 张业务表、索引与约束，并按部署当月动态生成两张审计日志表月度 RANGE 分区。
 */
public class V1__BaselineSchema extends BaseJavaMigration {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter YYYY_MM = DateTimeFormatter.ofPattern("yyyyMM");
    private static final DateTimeFormatter BOUND_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final int HISTORY_MONTHS = 6;
    private static final int BUFFER_MONTHS = 3;

    @Override
    public MigrationVersion getVersion() {
        return MigrationVersion.fromVersion("1");
    }

    @Override
    public void migrate(Context context) throws Exception {
        List<String> statements = new ArrayList<>(staticTablesDdl());
        statements.add(auditOperationLogDdl(buildMonthlyPartitions()));
        statements.add(auditLoginLogDdl(buildMonthlyPartitions()));
        statements.add(platformIdempotencyRecordDdl());
        executeStatements(context.getConnection(), statements);
    }

    private void executeStatements(Connection connection, List<String> statements) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            for (String ddl : statements) {
                statement.execute(ddl);
            }
        }
    }

    private String buildMonthlyPartitions() {
        YearMonth currentMonth = YearMonth.now(BUSINESS_ZONE);
        List<String> partitions = new ArrayList<>();
        for (int offset = -HISTORY_MONTHS; offset <= BUFFER_MONTHS; offset++) {
            YearMonth month = currentMonth.plusMonths(offset);
            LocalDate upperBound = month.plusMonths(1).atDay(1);
            partitions.add("  PARTITION p" + month.format(YYYY_MM)
                    + " VALUES LESS THAN ('" + upperBound.format(BOUND_FORMATTER) + " 00:00:00.000')");
        }
        return String.join(",\n", partitions);
    }

    private List<String> staticTablesDdl() {
        List<String> statements = new ArrayList<>();
        statements.addAll(BaselineSchemaPartOne.statements());
        statements.addAll(BaselineSchemaPartTwo.statements());
        statements.addAll(BaselineSchemaPartThree.statements());
        return statements;
    }

    private String auditOperationLogDdl(String partitions) {
        return """
                CREATE TABLE audit_operation_log (
                  id BIGINT UNSIGNED NOT NULL COMMENT '主键，雪花算法生成，跨分区全局唯一',
                  operate_time DATETIME(3) NOT NULL COMMENT '操作时间（UTC+8），分区键',
                  operator_id BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '操作人用户标识，系统或未登录场景为 0',
                  operator_account VARCHAR(64) NOT NULL DEFAULT '' COMMENT '操作人账号快照，导出保留完整账号，查询界面默认脱敏',
                  source_ip VARCHAR(64) NOT NULL DEFAULT '' COMMENT '来源地址',
                  module_type TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '模块类型：1 认证与会话 auth，2 用户管理 user，3 角色与授权 role，4 菜单与权限项 menu，5 部门管理 dept，6 系统配置 config，7 操作审计 audit（应用必须显式写入，默认值仅兜底）',
                  operation_type TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '操作类型：1 新增，2 修改，3 删除，4 启用，5 停用，6 授权变更，7 数据范围变更，8 重置密码，9 安全策略变更，10 强制下线，11 修改本人密码，12 查看用户完整信息，13 审计导出（应用必须显式写入，默认值仅兜底）',
                  target_type TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '操作对象类型：1 用户 user，2 角色 role，3 菜单或按钮权限项 menu，4 部门 dept，5 字典类型 dict_type，6 字典项 dict_item，7 参数 param，8 安全策略 security_policy，9 审计日志 audit_log，10 会话 session（应用必须显式写入，默认值仅兜底）',
                  target_id VARCHAR(64) NOT NULL DEFAULT '' COMMENT '操作对象标识',
                  target_name VARCHAR(128) NOT NULL DEFAULT '' COMMENT '操作对象名称快照；对象为 user 时记录真实姓名/登录账号（展示层脱敏），禁写密码、验证码、令牌等凭据',
                  result_status TINYINT UNSIGNED NOT NULL DEFAULT 2 COMMENT '结果：1 成功，2 失败（应用必须显式写入，默认值 2 仅防误记成功）',
                  change_before VARCHAR(4000) NOT NULL DEFAULT '' COMMENT '变更前值快照，紧凑 JSON 文本，仅记录发生变化字段的真实业务值，超长按字段级摘要加截断标记，禁写密码、密码散列、验证码、令牌等凭据',
                  change_after VARCHAR(4000) NOT NULL DEFAULT '' COMMENT '变更后值快照，口径同 change_before（记录真实非凭据值，展示层脱敏）',
                  extra_info VARCHAR(4000) NOT NULL DEFAULT '' COMMENT '扩展信息快照，如导出查询条件 JSON 文本（记录真实条件，展示层脱敏），禁写密码、验证码、令牌等凭据',
                  failure_reason VARCHAR(500) NOT NULL DEFAULT '' COMMENT '失败原因，仅失败记录填写',
                  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
                  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8），仅插入时写入',
                  PRIMARY KEY (id, operate_time),
                  KEY idx_audit_operation_log_operate_time_id (operate_time, id),
                  KEY idx_audit_operation_log_operator_account_operate_time_id (operator_account, operate_time, id),
                  KEY idx_audit_operation_log_operation_type_operate_time_id (operation_type, operate_time, id),
                  KEY idx_audit_operation_log_module_type_operate_time_id (module_type, operate_time, id)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='操作审计记录（MOD-AUDIT，高敏感，只追加，按操作时间月度分区）'
                PARTITION BY RANGE COLUMNS(operate_time) (
                %s
                );
                """.formatted(partitions);
    }

    private String auditLoginLogDdl(String partitions) {
        return """
                CREATE TABLE audit_login_log (
                  id BIGINT UNSIGNED NOT NULL COMMENT '主键，雪花算法生成，跨分区全局唯一',
                  operate_time DATETIME(3) NOT NULL COMMENT '操作时间（UTC+8），分区键',
                  login_account VARCHAR(64) NOT NULL DEFAULT '' COMMENT '登录账号快照，含被强制下线账号，查询界面默认脱敏，导出保留完整账号',
                  event_type TINYINT UNSIGNED NOT NULL DEFAULT 2 COMMENT '事件类型：1 登录成功，2 登录失败，3 退出登录，4 强制下线（应用必须显式写入，默认值 2 仅防误记成功）',
                  source_ip VARCHAR(64) NOT NULL DEFAULT '' COMMENT '来源地址',
                  result_status TINYINT UNSIGNED NOT NULL DEFAULT 2 COMMENT '结果：1 成功，2 失败（应用必须显式写入，默认值 2 仅防误记成功）',
                  failure_reason VARCHAR(500) NOT NULL DEFAULT '' COMMENT '失败原因，仅失败记录填写',
                  operator_id BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '强制下线操作人用户标识，其他事件为 0',
                  operator_account VARCHAR(64) NOT NULL DEFAULT '' COMMENT '强制下线操作人账号快照，其他事件为空串',
                  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
                  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8），仅插入时写入',
                  PRIMARY KEY (id, operate_time),
                  KEY idx_audit_login_log_operate_time_id (operate_time, id),
                  KEY idx_audit_login_log_login_account_event_type_operate_time_id (login_account, event_type, operate_time, id),
                  KEY idx_audit_login_log_source_ip_operate_time_id (source_ip, operate_time, id)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='登录日志记录（MOD-AUDIT，高敏感，只追加，按操作时间月度分区）'
                PARTITION BY RANGE COLUMNS(operate_time) (
                %s
                );
                """.formatted(partitions);
    }

    private String platformIdempotencyRecordDdl() {
        return """
                CREATE TABLE platform_idempotency_record (
                  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
                  interface_code VARCHAR(100) NOT NULL COMMENT '接口标识',
                  idempotency_key VARCHAR(100) NOT NULL COMMENT '幂等键，请求头 Idempotency-Key 归一化值',
                  request_hash CHAR(64) NOT NULL COMMENT '业务请求指纹（HMAC-SHA-256，64 位十六进制；以认证用户标识与接口白名单业务字段共同计算，认证用户标识仅进入摘要不单独落列；loginAccount/realName 经服务端受控密钥摘要参与比较且不保存明文；密码、验证码、令牌、密钥始终排除；密钥配置与轮换见 TD-RBAC-001 §6.1/§7）',
                  response_status SMALLINT UNSIGNED NOT NULL DEFAULT 200 COMMENT '首次响应 HTTP 状态码',
                  response_snapshot VARCHAR(4000) NOT NULL DEFAULT '' COMMENT '首次响应快照，仅非敏感业务响应字段，紧凑 JSON 文本',
                  expire_time DATETIME(3) NOT NULL COMMENT '物理清理时间（UTC+8），创建时间加 24 小时',
                  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
                  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
                  PRIMARY KEY (id),
                  UNIQUE KEY uk_platform_idempotency_record_interface_code_idempotency_key (interface_code, idempotency_key),
                  KEY idx_platform_idempotency_record_expire_time (expire_time)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='写接口幂等键与首次响应快照（平台支撑层，高敏感，24 小时物理清理）';
                """;
    }
}
