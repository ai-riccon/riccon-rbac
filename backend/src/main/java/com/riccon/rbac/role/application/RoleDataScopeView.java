package com.riccon.rbac.role.application;

import java.util.List;

/**
 * 角色数据范围配置响应视图。
 */
public record RoleDataScopeView(
        String roleId, String dataScopeType, List<String> customDeptIds, int version) {

    public RoleDataScopeView {
        customDeptIds = customDeptIds == null ? List.of() : List.copyOf(customDeptIds);
    }
}
