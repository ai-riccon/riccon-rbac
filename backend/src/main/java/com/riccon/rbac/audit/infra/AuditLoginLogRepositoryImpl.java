package com.riccon.rbac.audit.infra;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.riccon.rbac.audit.domain.AuditLoginLog;
import com.riccon.rbac.audit.domain.AuditLoginLogFilter;
import com.riccon.rbac.audit.domain.AuditLoginLogRepository;

/**
 * 登录日志只读仓储实现：将过滤条件转换为参数化 Mapper 查询并映射为领域记录。
 */
@Repository
public class AuditLoginLogRepositoryImpl implements AuditLoginLogRepository {

    private final AuditLoginLogMapper mapper;

    public AuditLoginLogRepositoryImpl(AuditLoginLogMapper mapper) {
        this.mapper = mapper;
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
