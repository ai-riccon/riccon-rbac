package com.riccon.rbac.menu.application;

/**
 * 菜单节点启停结果 DTO，字段与幂等快照白名单 menuId、enableStatus、version 一致。
 */
public record MenuStatusView(String menuId, String enableStatus, int version) {
}
