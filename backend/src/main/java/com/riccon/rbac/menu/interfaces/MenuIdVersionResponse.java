package com.riccon.rbac.menu.interfaces;

/**
 * 菜单节点新增/编辑响应数据（API-RBAC-004 MenuIdVersion）。
 */
public record MenuIdVersionResponse(String menuId, int version) {
}
