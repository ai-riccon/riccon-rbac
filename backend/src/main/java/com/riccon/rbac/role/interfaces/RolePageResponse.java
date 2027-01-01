package com.riccon.rbac.role.interfaces;

import java.util.List;

/**
 * 角色分页响应（API-RBAC-003 RolePage）。
 */
public record RolePageResponse(long total, List<RoleItemResponse> list) {
}
