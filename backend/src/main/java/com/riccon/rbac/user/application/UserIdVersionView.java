package com.riccon.rbac.user.application;

/**
 * 用户新增/编辑/重置密码结果视图。
 */
public record UserIdVersionView(String userId, int version) {
}
