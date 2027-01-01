package com.riccon.rbac.menu.interfaces;

/**
 * 菜单节点启停响应数据（API-RBAC-004 MenuStatusResult）。
 */
public record MenuStatusResultResponse(String menuId, String enableStatus, int version) {
}
