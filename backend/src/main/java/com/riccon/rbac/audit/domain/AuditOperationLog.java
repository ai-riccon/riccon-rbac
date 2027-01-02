package com.riccon.rbac.audit.domain;

import java.time.LocalDateTime;

/**
 * 操作审计日志领域只读记录，字段与 audit_operation_log 表一致。
 */
public record AuditOperationLog(
        long id,
        LocalDateTime operateTime,
        long operatorId,
        String operatorAccount,
        String sourceIp,
        int moduleType,
        int operationType,
        int targetType,
        String targetId,
        String targetName,
        int resultStatus,
        String changeBefore,
        String changeAfter,
        String extraInfo,
        String failureReason) {
}
