package com.riccon.rbac.menu.application;

/**
 * 菜单节点删除结果 DTO，仅包含幂等快照白名单字段 affectedRoleCount。
 */
public record MenuDeleteResultView(int affectedRoleCount) {
}
