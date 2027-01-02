package com.riccon.rbac.audit.application.query;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riccon.rbac.audit.domain.AuditCursor;
import com.riccon.rbac.audit.domain.AuditLoginLog;
import com.riccon.rbac.audit.domain.AuditLoginLogFilter;
import com.riccon.rbac.audit.domain.AuditLoginLogRepository;

/**
 * 登录日志查询应用服务：按条件分页/游标查询、封顶计数并生成下一页游标。
 */
@Service
public class LoginLogQueryService {

    private static final long TOTAL_CAP_LIMIT = 10_000L;
    private static final int TOTAL_CAPPED_VALUE = 10_001;

    private final AuditLoginLogRepository repository;
    private final AuditLogViewAssembler assembler;

    public LoginLogQueryService(AuditLoginLogRepository repository, AuditLogViewAssembler assembler) {
        this.repository = repository;
        this.assembler = assembler;
    }

    /** 解析原始查询参数并查询登录日志页。 */
    @Transactional(readOnly = true)
    public LoginLogPageView listLoginLogs(
            String startTime,
            String endTime,
            String loginAccount,
            String sourceIp,
            String resultStatus,
            String eventType,
            String pageNum,
            String pageSize,
            String cursor) {
        return listLoginLogs(AuditQueryParser.parseLoginLogQuery(
                startTime, endTime, loginAccount, sourceIp, resultStatus, eventType,
                pageNum, pageSize, cursor));
    }

    /** 查询登录日志页：按 operateTime 降序、logId 降序返回并计算封顶总数与 nextCursor。 */
    @Transactional(readOnly = true)
    public LoginLogPageView listLoginLogs(LoginLogQuery query) {
        AuditLoginLogFilter filter = new AuditLoginLogFilter(
                query.startTime(), query.endTime(), query.loginAccount(), query.sourceIp(),
                query.resultStatus(), query.eventType(), query.cursorTime(), query.cursorId(),
                query.offset(), query.pageSize() + 1);
        long count = repository.countCapped(filter);
        boolean totalCapped = count > TOTAL_CAP_LIMIT;
        int total = totalCapped ? TOTAL_CAPPED_VALUE : (int) count;
        List<AuditLoginLog> rows = repository.findPage(filter);
        boolean hasMore = rows.size() > query.pageSize();
        List<AuditLoginLog> pageRows = hasMore ? rows.subList(0, query.pageSize()) : rows;
        List<LoginLogItemView> items = pageRows.stream().map(assembler::toLoginItem).toList();
        String nextCursor = hasMore && !pageRows.isEmpty()
                ? AuditCursor.encode(pageRows.get(pageRows.size() - 1).operateTime(), pageRows.get(pageRows.size() - 1).id())
                : null;
        return new LoginLogPageView(total, totalCapped, items, nextCursor);
    }
}
