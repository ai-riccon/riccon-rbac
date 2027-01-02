package com.riccon.rbac.audit.application.export;

import java.time.LocalDateTime;

/**
 * 解析后的操作审计导出查询条件：时间范围、精确筛选与数据库枚举编码。
 */
public record OperationLogExportQuery(
        LocalDateTime startTime,
        LocalDateTime endTime,
        String operatorAccount,
        Integer moduleType,
        Integer operationType,
        Integer resultStatus) {
}
