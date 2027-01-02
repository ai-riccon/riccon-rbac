package com.riccon.rbac.audit.application.query;

import java.time.LocalDateTime;

/**
 * 已解析校验的操作审计查询条件：包含时间范围、精确筛选与浅翻页/游标分页参数。
 */
public record OperationLogQuery(
        LocalDateTime startTime,
        LocalDateTime endTime,
        String operatorAccount,
        Integer moduleType,
        Integer operationType,
        Integer resultStatus,
        int pageSize,
        int offset,
        LocalDateTime cursorTime,
        Long cursorId,
        boolean cursorMode) {
}
