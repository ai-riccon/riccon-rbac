package com.riccon.rbac.auth.application;

/**
 * 登录用户摘要视图，账号与姓名默认脱敏。
 */
public record LoginUserView(String userId, String loginAccount, String realName, String deptId) {
}
