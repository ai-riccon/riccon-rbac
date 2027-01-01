package com.riccon.rbac.role.interfaces;

import java.util.List;

/**
 * 角色数据范围配置结果响应（API-RBAC-003 RoleDataScopeResult）。
 */
public record RoleDataScopeResultResponse(
        String roleId, String dataScopeType, List<String> customDeptIds, int version) {
}
