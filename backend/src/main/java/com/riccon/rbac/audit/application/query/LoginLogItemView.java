package com.riccon.rbac.audit.application.query;

/**
 * 登录日志列表项视图：登录账号与强制下线操作人账号均已按默认规则脱敏。
 */
public record LoginLogItemView(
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
