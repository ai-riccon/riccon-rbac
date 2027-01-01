package com.riccon.rbac.role.api;

/**
 * MOD-ROLE 面向平台授权拦截公开的实时权限校验接口（IF-ROLE-12）。
 */
public interface PermissionCheckService {

    /**
     * 实时判断用户是否具备指定权限标识。
     *
     * @param userId 认证上下文中的用户标识
     * @param permissionCode 权限标识
     * @return 具备权限时返回 true；用户、角色、菜单任一不满足时返回 false
     */
    boolean hasPermission(long userId, String permissionCode);
}
