package com.riccon.rbac.audit.application.query;

import java.util.List;

/**
 * 操作审计分页或游标响应视图：total 封顶 10001，nextCursor 仅无更多记录时为 null。
 */
public record OperationLogPageView(
        int total, boolean totalCapped, List<OperationLogItemView> list, String nextCursor) {
}
