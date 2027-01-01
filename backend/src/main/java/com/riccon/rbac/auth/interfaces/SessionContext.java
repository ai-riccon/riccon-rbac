package com.riccon.rbac.auth.interfaces;

/**
 * 当前会话认证上下文响应载荷（API-RBAC-001-09 SessionContext）。
 */
public record SessionContext(
        String userId,
        String loginAccount,
        String realName,
        String deptId,
        boolean passwordChangeRequired,
        boolean passwordExpired) {
}
