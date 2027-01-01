package com.riccon.rbac.role.application;

/**
 * 角色启停响应视图。
 */
public record RoleStatusView(String roleId, String enableStatus, int version) {
}
