package com.riccon.rbac.audit.domain;

import java.time.LocalDateTime;

/**
 * 登录日志领域只读记录，字段与 audit_login_log 表一致。
 */
public record AuditLoginLog(
        long id,
        LocalDateTime operateTime,
        String loginAccount,
        int eventType,
        String sourceIp,
        int resultStatus,
        String failureReason,
        long operatorId,
        String operatorAccount) {
}
