package com.riccon.rbac.audit.application.query;

import java.time.LocalDateTime;

/**
 * 已解析校验的登录日志查询条件：包含时间范围、精确筛选与浅翻页/游标分页参数。
 */
public record LoginLogQuery(
        LocalDateTime startTime,
        LocalDateTime endTime,
        String loginAccount,
        String sourceIp,
        Integer resultStatus,
        Integer eventType,
        int pageSize,
        int offset,
        LocalDateTime cursorTime,
        Long cursorId,
        boolean cursorMode) {
}
