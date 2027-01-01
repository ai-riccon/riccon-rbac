package com.riccon.rbac.menu.interfaces;

/**
 * 菜单节点删除响应数据（API-RBAC-004 DeleteMenuResult）。
 */
public record DeleteMenuResultResponse(int affectedRoleCount) {
}
