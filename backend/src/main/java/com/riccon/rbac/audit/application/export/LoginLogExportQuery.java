package com.riccon.rbac.audit.application.export;

import java.time.LocalDateTime;

/**
 * 解析后的登录日志导出查询条件：时间范围、精确筛选与数据库枚举编码。
 */
public record LoginLogExportQuery(
        LocalDateTime startTime,
        LocalDateTime endTime,
        String loginAccount,
        String sourceIp,
        Integer resultStatus,
        Integer eventType) {
}
