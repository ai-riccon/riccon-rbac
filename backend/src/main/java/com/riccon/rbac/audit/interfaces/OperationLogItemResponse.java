package com.riccon.rbac.audit.interfaces;

/**
 * 操作审计列表项响应体，字段与 API-RBAC-007 OperationLogItem 一致。
 */
public record OperationLogItemResponse(
        String logId,
        String operateTime,
        String operatorId,
        String operatorAccount,
        String sourceIp,
        String moduleType,
        String operationType,
        String targetType,
        String targetId,
        String targetName,
        String resultStatus,
        String changeBefore,
        String changeAfter,
        String extraInfo,
        String failureReason) {
}
