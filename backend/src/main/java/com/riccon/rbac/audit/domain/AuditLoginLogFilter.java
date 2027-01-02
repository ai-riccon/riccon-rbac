package com.riccon.rbac.audit.domain;

import java.time.LocalDateTime;

/**
 * 登录日志分页查询条件：包含时间范围、精确筛选、复合游标与 LIMIT/OFFSET。
 */
public record AuditLoginLogFilter(
        LocalDateTime startTime,
        LocalDateTime endTime,
        String loginAccount,
        String sourceIp,
        Integer resultStatus,
        Integer eventType,
        LocalDateTime cursorTime,
        Long cursorId,
        int offset,
        int limit) {
}
