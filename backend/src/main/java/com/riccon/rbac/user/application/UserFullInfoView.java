package com.riccon.rbac.user.application;

/**
 * 用户完整姓名与登录账号视图（敏感）。
 */
public record UserFullInfoView(String userId, String loginAccount, String realName) {
}
