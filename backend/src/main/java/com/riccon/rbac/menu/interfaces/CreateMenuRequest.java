package com.riccon.rbac.menu.interfaces;

/**
 * 新增菜单节点请求体（API-RBAC-004-02 CreateMenuRequest）。
 */
public record CreateMenuRequest(
        String parentId,
        String menuName,
        String menuType,
        String permissionCode,
        Integer displayOrder,
        String enableStatus) {
}
