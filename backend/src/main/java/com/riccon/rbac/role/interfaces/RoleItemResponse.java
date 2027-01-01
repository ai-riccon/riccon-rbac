package com.riccon.rbac.role.interfaces;

import java.util.List;

/**
 * 角色列表项响应（API-RBAC-003 RoleItem）。
 */
public record RoleItemResponse(
        String roleId,
        String roleName,
        String roleCode,
        String enableStatus,
        String dataScopeType,
        List<String> customDeptIds,
        String remark,
        boolean isBuiltin,
        int userCount,
        int version) {
}
