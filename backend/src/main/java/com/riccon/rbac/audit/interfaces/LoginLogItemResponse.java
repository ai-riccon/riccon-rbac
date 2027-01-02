package com.riccon.rbac.audit.interfaces;

/**
 * 登录日志列表项响应体，字段与 API-RBAC-007 LoginLogItem 一致。
 */
public record LoginLogItemResponse(
        String logId,
        String operateTime,
        String loginAccount,
        String eventType,
        String sourceIp,
        String resultStatus,
        String failureReason,
        String operatorId,
        String operatorAccount) {
}
