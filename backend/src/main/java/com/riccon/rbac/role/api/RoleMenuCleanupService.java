package com.riccon.rbac.role.api;

/**
 * MOD-ROLE 面向 MOD-MENU 提供的菜单节点删除角色授权清理公开应用接口（IF-ROLE-15）。
 */
public interface RoleMenuCleanupService {

    /**
     * 清理全部角色对指定菜单或按钮节点的授权，并在同一事务内对受影响角色（去重）递增角色版本号。
     *
     * @param menuId 菜单或按钮节点标识
     * @return 受影响角色数（去重）；无有效角色授权时返回 0
     */
    int cleanupMenuRoleAssignments(long menuId);
}
