package com.riccon.rbac.role.interfaces;

import java.util.List;

/**
 * 角色权限项分配请求体（API-RBAC-003-05 AssignRoleMenusRequest）。
 */
public record AssignRoleMenusRequest(List<String> menuIds, Integer version) {
}
