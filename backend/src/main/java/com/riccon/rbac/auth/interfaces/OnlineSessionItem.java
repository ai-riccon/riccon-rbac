package com.riccon.rbac.auth.interfaces;

/**
 * 在线会话列表项响应载荷（API-RBAC-001-04 OnlineSessionItem）。
 */
public record OnlineSessionItem(
        String userId,
        String loginAccount,
        String loginTime,
        String lastActiveTime,
        String sourceIp) {
}
