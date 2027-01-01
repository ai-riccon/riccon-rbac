package com.riccon.rbac.menu.interfaces;

/**
 * 菜单节点启停请求体（API-RBAC-004-04 UpdateMenuStatusRequest）。
 */
public record UpdateMenuStatusRequest(String enableStatus, Integer version) {
}
