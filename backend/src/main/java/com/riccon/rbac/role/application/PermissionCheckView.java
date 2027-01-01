package com.riccon.rbac.role.application;

/**
 * 服务端权限校验通过结果出参视图。
 *
 * @param permissionCode 被校验的权限标识
 * @param allowed 校验结果；仅允许时返回
 */
public record PermissionCheckView(String permissionCode, boolean allowed) {
}
