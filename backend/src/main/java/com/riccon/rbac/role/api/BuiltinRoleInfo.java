package com.riccon.rbac.role.api;

/**
 * IF-ROLE-17 内置超级管理员角色初始化结果值对象。
 */
public record BuiltinRoleInfo(
        long roleId,
        String roleName,
        String roleCode,
        int version,
        boolean created) {
}
