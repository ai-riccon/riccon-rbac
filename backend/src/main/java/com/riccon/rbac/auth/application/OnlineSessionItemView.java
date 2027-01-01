package com.riccon.rbac.auth.application;

/**
 * 在线会话列表项视图（API-RBAC-001-04 OnlineSessionItem）。
 */
public record OnlineSessionItemView(
        String userId,
        String loginAccount,
        String loginTime,
        String lastActiveTime,
        String sourceIp) {
}
