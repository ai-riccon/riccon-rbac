package com.riccon.rbac.audit.domain;

import java.time.LocalDateTime;

/**
 * 操作审计日志分页查询条件：包含时间范围、精确筛选、复合游标与 LIMIT/OFFSET。
 */
public record AuditOperationLogFilter(
        LocalDateTime startTime,
        LocalDateTime endTime,
        String operatorAccount,
        Integer moduleType,
        Integer operationType,
        Integer resultStatus,
        LocalDateTime cursorTime,
        Long cursorId,
        int offset,
        int limit) {
}
