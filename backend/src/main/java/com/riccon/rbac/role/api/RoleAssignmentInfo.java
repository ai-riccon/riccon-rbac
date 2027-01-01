package com.riccon.rbac.role.api;

/**
 * IF-ROLE-16 角色摘要公开值对象。
 */
public record RoleAssignmentInfo(
        long roleId,
        String roleName,
        String roleCode,
        String enableStatus,
        boolean builtin) {
}
