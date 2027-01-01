package com.riccon.rbac.role.application.permission;

import java.util.List;

import com.riccon.rbac.menu.api.MenuNodeDetails;

/**
 * 当前用户实时权限求值快照：用户有效、内置角色标记、生效权限标识集合与当次加载的全部菜单节点。
 *
 * @param activeUser 用户存在且启用
 * @param builtin 用户拥有启用内置超级管理员角色
 * @param permissionCodes 生效权限标识集合（去重、升序）
 * @param menuNodes 本次实时查询加载的全部未删除菜单节点（含生效标记）
 */
public record PermissionSnapshot(
        boolean activeUser,
        boolean builtin,
        List<String> permissionCodes,
        List<MenuNodeDetails> menuNodes) {

    public PermissionSnapshot {
        permissionCodes = permissionCodes == null ? List.of() : List.copyOf(permissionCodes);
        menuNodes = menuNodes == null ? List.of() : List.copyOf(menuNodes);
    }

    /**
     * 是否存在指定生效权限标识或拥有内置超级管理员角色。
     *
     * @param permissionCode 权限标识
     * @return 允许返回 true
     */
    public boolean allows(String permissionCode) {
        if (!activeUser || permissionCode == null || permissionCode.isBlank()) {
            return false;
        }
        if (builtin) {
            return true;
        }
        return permissionCodes.contains(permissionCode);
    }

    /**
     * 空权限快照：用户不存在或已停用时默认拒绝。
     *
     * @return 默认拒绝快照
     */
    public static PermissionSnapshot inactive() {
        return new PermissionSnapshot(false, false, List.of(), List.of());
    }
}
