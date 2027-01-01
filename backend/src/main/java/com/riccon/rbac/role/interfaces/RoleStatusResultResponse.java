package com.riccon.rbac.role.interfaces;

/**
 * 角色启停结果响应（API-RBAC-003 RoleStatusResult）。
 */
public record RoleStatusResultResponse(String roleId, String enableStatus, int version) {
}
