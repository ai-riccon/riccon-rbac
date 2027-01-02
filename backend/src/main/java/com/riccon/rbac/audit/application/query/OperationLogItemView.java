package com.riccon.rbac.audit.application.query;

/**
 * 操作审计列表项视图：账号、姓名与快照均已按默认规则脱敏。
 */
public record OperationLogItemView(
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
