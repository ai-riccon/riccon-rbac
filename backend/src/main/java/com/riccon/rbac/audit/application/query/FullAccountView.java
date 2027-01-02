package com.riccon.rbac.audit.application.query;

/**
 * 完整审计账号敏感视图：仅经授权完整账号接口返回，操作审计 loginAccount 为 null，登录日志按事件返回。
 */
public record FullAccountView(
        String logType,
        String logId,
        String operateTime,
        String operatorAccount,
        String loginAccount) {
}
