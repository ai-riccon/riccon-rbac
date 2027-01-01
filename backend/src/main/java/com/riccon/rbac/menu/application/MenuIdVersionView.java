package com.riccon.rbac.menu.application;

/**
 * 菜单节点新增/编辑结果 DTO，仅包含幂等快照白名单字段 menuId 与 version。
 */
public record MenuIdVersionView(String menuId, int version) {
}
