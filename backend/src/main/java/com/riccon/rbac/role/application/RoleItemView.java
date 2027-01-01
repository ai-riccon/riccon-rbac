package com.riccon.rbac.role.application;

import java.util.List;

/**
 * 角色列表项视图。
 */
public record RoleItemView(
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

    public RoleItemView {
        customDeptIds = customDeptIds == null ? List.of() : List.copyOf(customDeptIds);
    }
}
