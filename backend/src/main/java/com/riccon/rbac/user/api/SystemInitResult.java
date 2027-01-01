package com.riccon.rbac.user.api;

/**
 * 系统初始化结果。
 */
public record SystemInitResult(
        long rootDeptId,
        long builtinRoleId,
        long adminUserId,
        boolean initialized) {
}
