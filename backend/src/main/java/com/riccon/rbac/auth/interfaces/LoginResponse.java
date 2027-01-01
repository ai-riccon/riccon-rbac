package com.riccon.rbac.auth.interfaces;

/**
 * 登录成功响应载荷（API-RBAC-001-02）。
 */
public record LoginResponse(
        String token,
        String expiresAt,
        boolean passwordChangeRequired,
        boolean passwordExpired,
        LoginUser user) {
}
