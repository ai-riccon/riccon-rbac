package com.riccon.rbac.audit.infra;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.riccon.rbac.audit.domain.AuditOperationLog;
import com.riccon.rbac.audit.domain.AuditOperationLogFilter;
import com.riccon.rbac.audit.domain.AuditOperationLogRepository;

/**
 * 操作审计日志只读仓储实现：将过滤条件转换为参数化 Mapper 查询并映射为领域记录。
 */
@Repository
public class AuditOperationLogRepositoryImpl implements AuditOperationLogRepository {

    private final AuditOperationLogMapper mapper;

    public AuditOperationLogRepositoryImpl(AuditOperationLogMapper mapper) {
        this.mapper = mapper;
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
