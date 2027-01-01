package com.riccon.rbac.role.interfaces;

import java.util.List;

/**
 * 角色数据范围配置请求体（API-RBAC-003-06 UpdateRoleDataScopeRequest）。
 */
public record UpdateRoleDataScopeRequest(
        String dataScopeType, List<String> customDeptIds, Integer version) {
}
