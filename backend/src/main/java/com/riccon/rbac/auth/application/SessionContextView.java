package com.riccon.rbac.auth.application;

/**
 * 当前会话认证上下文视图（API-RBAC-001-09 SessionContext）。
 */
public record SessionContextView(
        String userId,
        String loginAccount,
        String realName,
        String deptId,
        boolean passwordChangeRequired,
        boolean passwordExpired) {
}
