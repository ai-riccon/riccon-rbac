package com.riccon.rbac.audit.infra;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.riccon.rbac.audit.domain.AuditLoginLog;
import com.riccon.rbac.audit.domain.AuditLoginLogFilter;
import com.riccon.rbac.audit.domain.AuditLoginLogRepository;

/**
 * 登录日志只读仓储实现：查询接口经参数化 MyBatis Mapper，导出批量查询经带语句超时的
 * JdbcTemplate PreparedStatement，仅访问本模块独占表且不提供修改删除能力。
 */
@Repository
public class AuditLoginLogRepositoryImpl implements AuditLoginLogRepository {

    private static final String EXPORT_SELECT = "SELECT id, operate_time, login_account, event_type, source_ip, "
            + "result_status, failure_reason, operator_id, operator_account FROM audit_login_log WHERE 1 = 1";

    private final AuditLoginLogMapper mapper;
    private final JdbcTemplate jdbcTemplate;

    public AuditLoginLogRepositoryImpl(AuditLoginLogMapper mapper, JdbcTemplate jdbcTemplate) {
        this.mapper = mapper;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<AuditLoginLog> findPage(AuditLoginLogFilter filter) {
        return mapper.selectPage(
                        filter.startTime(),
                        filter.endTime(),
                        filter.loginAccount(),
                        filter.sourceIp(),
                        filter.resultStatus(),
                        filter.eventType(),
                        filter.cursorTime(),
                        filter.cursorId(),
                        filter.limit(),
                        filter.offset())
                .stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public List<AuditLoginLog> findExportBatch(AuditLoginLogFilter filter, int queryTimeoutSeconds) {
        StringBuilder sql = new StringBuilder(EXPORT_SELECT);
        List<Object> parameters = new ArrayList<>();
        appendFilter(sql, parameters, filter);
        sql.append(" ORDER BY operate_time DESC, id DESC LIMIT ?");
        parameters.add(filter.limit());
        return jdbcTemplate.query(connection -> {
            PreparedStatement statement = connection.prepareStatement(sql.toString());
            if (queryTimeoutSeconds > 0) {
                statement.setQueryTimeout(queryTimeoutSeconds);
            }
            for (int index = 0; index < parameters.size(); index++) {
                statement.setObject(index + 1, parameters.get(index));
            }
            return statement;
        }, (resultSet, rowNum) -> toDomain(mapRecord(resultSet)));
    }

    @Override
    public long countCapped(AuditLoginLogFilter filter) {
        return mapper.countCapped(
                filter.startTime(),
                filter.endTime(),
                filter.loginAccount(),
                filter.sourceIp(),
                filter.resultStatus(),
                filter.eventType(),
                null,
                null);
    }

    @Override
    public Optional<AuditLoginLog> findByIdAndOperateTime(long id, LocalDateTime operateTime) {
        return Optional.ofNullable(mapper.selectByIdAndOperateTime(id, operateTime)).map(this::toDomain);
    }

    private void appendFilter(StringBuilder sql, List<Object> parameters, AuditLoginLogFilter filter) {
        if (filter.startTime() != null) {
            sql.append(" AND operate_time >= ?");
            parameters.add(filter.startTime());
        }
        if (filter.endTime() != null) {
            sql.append(" AND operate_time < ?");
            parameters.add(filter.endTime());
        }
        if (filter.loginAccount() != null) {
            sql.append(" AND login_account = ?");
            parameters.add(filter.loginAccount());
        }
        if (filter.sourceIp() != null) {
            sql.append(" AND source_ip = ?");
            parameters.add(filter.sourceIp());
        }
        if (filter.resultStatus() != null) {
            sql.append(" AND result_status = ?");
            parameters.add(filter.resultStatus());
        }
        if (filter.eventType() != null) {
            sql.append(" AND event_type = ?");
            parameters.add(filter.eventType());
        }
        if (filter.cursorTime() != null) {
            sql.append(" AND (operate_time < ? OR (operate_time = ? AND id < ?))");
            parameters.add(filter.cursorTime());
            parameters.add(filter.cursorTime());
            parameters.add(filter.cursorId());
        }
    }

    private AuditLoginLogRecord mapRecord(ResultSet resultSet) throws SQLException {
        AuditLoginLogRecord record = new AuditLoginLogRecord();
        record.setId(resultSet.getLong("id"));
        record.setOperateTime(resultSet.getTimestamp("operate_time").toLocalDateTime());
        record.setLoginAccount(resultSet.getString("login_account"));
        record.setEventType(resultSet.getInt("event_type"));
        record.setSourceIp(resultSet.getString("source_ip"));
        record.setResultStatus(resultSet.getInt("result_status"));
        record.setFailureReason(resultSet.getString("failure_reason"));
        record.setOperatorId(resultSet.getLong("operator_id"));
        record.setOperatorAccount(resultSet.getString("operator_account"));
        return record;
    }

    private AuditLoginLog toDomain(AuditLoginLogRecord record) {
        return new AuditLoginLog(
                value(record.getId()),
                record.getOperateTime(),
                text(record.getLoginAccount()),
                value(record.getEventType()),
                text(record.getSourceIp()),
                value(record.getResultStatus()),
                text(record.getFailureReason()),
                value(record.getOperatorId()),
                text(record.getOperatorAccount()));
    }

    private long value(Long number) {
        return number == null ? 0L : number;
    }

    private int value(Integer number) {
        return number == null ? 0 : number;
    }

    private String text(String value) {
        return value == null ? "" : value;
    }
}
