package com.riccon.rbac.audit.infra;

import java.sql.PreparedStatement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.riccon.rbac.audit.domain.AuditOperationLog;
import com.riccon.rbac.audit.domain.AuditOperationLogFilter;
import com.riccon.rbac.audit.domain.AuditOperationLogRepository;

/**
 * 操作审计日志只读仓储实现：查询接口经参数化 MyBatis Mapper，导出批量查询经带语句超时的
 * JdbcTemplate PreparedStatement，仅访问本模块独占表且不提供修改删除能力。
 */
@Repository
public class AuditOperationLogRepositoryImpl implements AuditOperationLogRepository {

    private static final String EXPORT_SELECT = "SELECT id, operate_time, operator_id, operator_account, source_ip, "
            + "module_type, operation_type, target_type, target_id, target_name, result_status, change_before, "
            + "change_after, extra_info, failure_reason FROM audit_operation_log WHERE 1 = 1";

    private final AuditOperationLogMapper mapper;
    private final JdbcTemplate jdbcTemplate;

    public AuditOperationLogRepositoryImpl(AuditOperationLogMapper mapper, JdbcTemplate jdbcTemplate) {
        this.mapper = mapper;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<AuditOperationLog> findPage(AuditOperationLogFilter filter) {
        return mapper.selectPage(
                        filter.startTime(),
                        filter.endTime(),
                        filter.operatorAccount(),
                        filter.moduleType(),
                        filter.operationType(),
                        filter.resultStatus(),
                        filter.cursorTime(),
                        filter.cursorId(),
                        filter.limit(),
                        filter.offset())
                .stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public List<AuditOperationLog> findExportBatch(AuditOperationLogFilter filter, int queryTimeoutSeconds) {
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
    public long countCapped(AuditOperationLogFilter filter) {
        return mapper.countCapped(
                filter.startTime(),
                filter.endTime(),
                filter.operatorAccount(),
                filter.moduleType(),
                filter.operationType(),
                filter.resultStatus(),
                null,
                null);
    }

    @Override
    public Optional<AuditOperationLog> findByIdAndOperateTime(long id, LocalDateTime operateTime) {
        return Optional.ofNullable(mapper.selectByIdAndOperateTime(id, operateTime)).map(this::toDomain);
    }

    private void appendFilter(StringBuilder sql, List<Object> parameters, AuditOperationLogFilter filter) {
        if (filter.startTime() != null) {
            sql.append(" AND operate_time >= ?");
            parameters.add(filter.startTime());
        }
        if (filter.endTime() != null) {
            sql.append(" AND operate_time < ?");
            parameters.add(filter.endTime());
        }
        if (filter.operatorAccount() != null) {
            sql.append(" AND operator_account = ?");
            parameters.add(filter.operatorAccount());
        }
        if (filter.moduleType() != null) {
            sql.append(" AND module_type = ?");
            parameters.add(filter.moduleType());
        }
        if (filter.operationType() != null) {
            sql.append(" AND operation_type = ?");
            parameters.add(filter.operationType());
        }
        if (filter.resultStatus() != null) {
            sql.append(" AND result_status = ?");
            parameters.add(filter.resultStatus());
        }
        if (filter.cursorTime() != null) {
            sql.append(" AND (operate_time < ? OR (operate_time = ? AND id < ?))");
            parameters.add(filter.cursorTime());
            parameters.add(filter.cursorTime());
            parameters.add(filter.cursorId());
        }
    }

    private AuditOperationLogRecord mapRecord(java.sql.ResultSet resultSet) throws java.sql.SQLException {
        AuditOperationLogRecord record = new AuditOperationLogRecord();
        record.setId(resultSet.getLong("id"));
        record.setOperateTime(resultSet.getTimestamp("operate_time").toLocalDateTime());
        record.setOperatorId(resultSet.getLong("operator_id"));
        record.setOperatorAccount(resultSet.getString("operator_account"));
        record.setSourceIp(resultSet.getString("source_ip"));
        record.setModuleType(resultSet.getInt("module_type"));
        record.setOperationType(resultSet.getInt("operation_type"));
        record.setTargetType(resultSet.getInt("target_type"));
        record.setTargetId(resultSet.getString("target_id"));
        record.setTargetName(resultSet.getString("target_name"));
        record.setResultStatus(resultSet.getInt("result_status"));
        record.setChangeBefore(resultSet.getString("change_before"));
        record.setChangeAfter(resultSet.getString("change_after"));
        record.setExtraInfo(resultSet.getString("extra_info"));
        record.setFailureReason(resultSet.getString("failure_reason"));
        return record;
    }

    private AuditOperationLog toDomain(AuditOperationLogRecord record) {
        return new AuditOperationLog(
                value(record.getId()),
                record.getOperateTime(),
                value(record.getOperatorId()),
                text(record.getOperatorAccount()),
                text(record.getSourceIp()),
                value(record.getModuleType()),
                value(record.getOperationType()),
                value(record.getTargetType()),
                text(record.getTargetId()),
                text(record.getTargetName()),
                value(record.getResultStatus()),
                text(record.getChangeBefore()),
                text(record.getChangeAfter()),
                text(record.getExtraInfo()),
                text(record.getFailureReason()));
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
