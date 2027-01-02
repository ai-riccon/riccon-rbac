package com.riccon.rbac.audit.interfaces;

/**
 * 完整审计账号敏感响应体，字段与 API-RBAC-007 FullAccountResult 一致。
 */
public record FullAccountResultResponse(
        String logType,
        String logId,
        String operateTime,
        String operatorAccount,
        String loginAccount) {
}
