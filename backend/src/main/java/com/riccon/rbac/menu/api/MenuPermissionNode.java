package com.riccon.rbac.menu.api;

/**
 * 菜单或按钮权限项元数据与实时生效状态公开记录（IF-MENU-06）。
 *
 * @param menuId 菜单或按钮节点标识
 * @param parentId 上级节点标识，根级为 0
 * @param menuName 节点名称
 * @param menuType 节点类型编码：MENU 或 BUTTON
 * @param permissionCode 权限标识（模块:资源:操作）
 * @param effective 节点自身及全部祖先当前均启用时为 true
 */
public record MenuPermissionNode(
        long menuId,
        long parentId,
        String menuName,
        String menuType,
        String permissionCode,
        boolean effective) {
}
