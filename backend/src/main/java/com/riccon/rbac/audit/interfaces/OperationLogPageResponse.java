package com.riccon.rbac.audit.interfaces;

import java.util.List;

/**
 * 操作审计分页或游标响应体，字段与 API-RBAC-007 OperationLogPage 一致。
 */
public record OperationLogPageResponse(
        int total, boolean totalCapped, List<OperationLogItemResponse> list, String nextCursor) {
}
