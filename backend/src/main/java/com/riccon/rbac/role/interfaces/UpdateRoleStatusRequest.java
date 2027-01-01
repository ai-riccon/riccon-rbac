package com.riccon.rbac.role.interfaces;

/**
 * 角色启停请求体（API-RBAC-003-07 UpdateRoleStatusRequest）。
 */
public record UpdateRoleStatusRequest(String enableStatus, Integer version) {
}
