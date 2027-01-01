package com.riccon.rbac.menu.interfaces;

/**
 * 编辑菜单节点请求体（API-RBAC-004-03 UpdateMenuRequest）。
 */
public record UpdateMenuRequest(
        String parentId,
        String menuName,
        String menuType,
        String permissionCode,
        Integer displayOrder,
        String enableStatus,
        Integer version) {
}
