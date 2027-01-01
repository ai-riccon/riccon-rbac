package com.riccon.rbac.role.application;

import java.util.List;

/**
 * 角色详情视图。
 */
public record RoleDetailView(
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
        List<RolePermissionItemView> permissionItems) {

    public RoleDetailView {
        customDeptIds = customDeptIds == null ? List.of() : List.copyOf(customDeptIds);
        permissionItems = permissionItems == null ? List.of() : List.copyOf(permissionItems);
    }
}
