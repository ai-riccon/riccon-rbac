package com.riccon.rbac.audit.api;

import java.time.LocalDateTime;

/**
 * 操作审计写入命令，禁止携带密码、验证码、令牌或密码散列。
 */
public record OperationLogCommand(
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
