package com.riccon.rbac.auth.interfaces;

/**
 * 登录成功响应中的当前用户摘要（默认脱敏）。
 */
public record LoginUser(String userId, String loginAccount, String realName, String deptId) {
}
