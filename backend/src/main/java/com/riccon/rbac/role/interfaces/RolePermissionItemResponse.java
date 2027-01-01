package com.riccon.rbac.role.interfaces;

/**
 * 角色已分配权限项响应（API-RBAC-003 PermissionItem）。
 */
public record RolePermissionItemResponse(
        String menuId, String parentId, String menuName, String menuType, String permissionCode) {
}
