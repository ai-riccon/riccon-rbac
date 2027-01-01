package com.riccon.rbac.auth.application;

/**
 * 登录成功结果视图。
 */
public record LoginView(
        String token,
        String expiresAt,
        boolean passwordChangeRequired,
        boolean passwordExpired,
        LoginUserView user) {
}
