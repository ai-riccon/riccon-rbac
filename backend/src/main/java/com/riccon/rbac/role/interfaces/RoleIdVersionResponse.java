package com.riccon.rbac.role.interfaces;

/**
 * 角色新增/编辑/权限项分配响应（API-RBAC-003 RoleIdVersion）。
 */
public record RoleIdVersionResponse(String roleId, int version) {
}
