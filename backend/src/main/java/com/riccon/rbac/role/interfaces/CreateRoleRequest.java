package com.riccon.rbac.role.interfaces;

import java.util.List;

/**
 * 新增角色请求体（API-RBAC-003-03 CreateRoleRequest）。
 */
public record CreateRoleRequest(
        String roleName,
        String roleCode,
        String enableStatus,
        String dataScopeType,
        List<String> customDeptIds,
        String remark,
        List<String> menuIds) {
}
