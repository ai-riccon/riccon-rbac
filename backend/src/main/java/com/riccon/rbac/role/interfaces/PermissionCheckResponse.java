package com.riccon.rbac.role.interfaces;

/**
 * 服务端权限校验通过响应体（API-RBAC-003-12）。
 */
public record PermissionCheckResponse(String permissionCode, boolean allowed) {
}
