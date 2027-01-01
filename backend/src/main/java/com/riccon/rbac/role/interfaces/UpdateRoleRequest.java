package com.riccon.rbac.role.interfaces;

/**
 * 编辑角色请求体（API-RBAC-003-04 UpdateRoleRequest）。
 */
public record UpdateRoleRequest(String roleName, String roleCode, String remark, Integer version) {
}
