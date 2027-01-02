package com.riccon.rbac.audit.application.query;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riccon.rbac.audit.domain.AuditCursor;
import com.riccon.rbac.audit.domain.AuditOperationLog;
import com.riccon.rbac.audit.domain.AuditOperationLogFilter;
import com.riccon.rbac.audit.domain.AuditOperationLogRepository;

/**
 * 操作审计查询应用服务：按条件分页/游标查询、封顶计数并生成下一页游标。
 */
@Service
public class OperationLogQueryService {

    private static final long TOTAL_CAP_LIMIT = 10_000L;
    private static final int TOTAL_CAPPED_VALUE = 10_001;

    private final AuditOperationLogRepository repository;
    private final AuditLogViewAssembler assembler;

    public OperationLogQueryService(AuditOperationLogRepository repository, AuditLogViewAssembler assembler) {
        this.repository = repository;
        this.assembler = assembler;
    }

    /** 解析原始查询参数并查询操作审计日志页。 */
    @Transactional(readOnly = true)
    public OperationLogPageView listOperationLogs(
            String startTime,
            String endTime,
            String operatorAccount,
            String moduleType,
            String operationType,
            String resultStatus,
            String pageNum,
            String pageSize,
            String cursor) {
        return listOperationLogs(AuditQueryParser.parseOperationLogQuery(
                startTime, endTime, operatorAccount, moduleType, operationType, resultStatus,
                pageNum, pageSize, cursor));
    }

    /** 查询操作审计日志页：按 operateTime 降序、logId 降序返回并计算封顶总数与 nextCursor。 */
    @Transactional(readOnly = true)
    public OperationLogPageView listOperationLogs(OperationLogQuery query) {
        AuditOperationLogFilter filter = new AuditOperationLogFilter(
                query.startTime(), query.endTime(), query.operatorAccount(), query.moduleType(),
                query.operationType(), query.resultStatus(), query.cursorTime(), query.cursorId(),
                query.offset(), query.pageSize() + 1);
        long count = repository.countCapped(filter);
        boolean totalCapped = count > TOTAL_CAP_LIMIT;
        int total = totalCapped ? TOTAL_CAPPED_VALUE : (int) count;
        List<AuditOperationLog> rows = repository.findPage(filter);
        boolean hasMore = rows.size() > query.pageSize();
        List<AuditOperationLog> pageRows = hasMore ? rows.subList(0, query.pageSize()) : rows;
        List<OperationLogItemView> items = pageRows.stream().map(assembler::toOperationItem).toList();
        String nextCursor = hasMore && !pageRows.isEmpty()
                ? AuditCursor.encode(pageRows.get(pageRows.size() - 1).operateTime(), pageRows.get(pageRows.size() - 1).id())
                : null;
        return new OperationLogPageView(total, totalCapped, items, nextCursor);
    }
}
