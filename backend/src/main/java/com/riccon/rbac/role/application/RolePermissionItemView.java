package com.riccon.rbac.role.application;

/**
 * 角色已分配权限项视图。
 */
public record RolePermissionItemView(
        String menuId, String parentId, String menuName, String menuType, String permissionCode) {
}
