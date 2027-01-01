package com.riccon.rbac.role.interfaces;

import java.util.List;

/**
 * 角色详情响应（API-RBAC-003 RoleDetail）。
 */
public record RoleDetailResponse(
        String roleId,
        String roleName,
        String roleCode,
        String enableStatus,
        String dataScopeType,
        List<String> customDeptIds,
        String remark,
        boolean isBuiltin,
        int userCount,
        int version,
        List<RolePermissionItemResponse> permissionItems) {
}
