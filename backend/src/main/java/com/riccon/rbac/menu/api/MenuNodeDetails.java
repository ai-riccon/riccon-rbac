package com.riccon.rbac.menu.api;

/**
 * 菜单树节点完整元数据与实时生效状态公开记录（IF-MENU-06）。
 *
 * @param menuId 菜单节点标识
 * @param parentId 上级节点标识，根级为 0
 * @param menuName 节点名称
 * @param menuType 节点类型编码：DIRECTORY/MENU/BUTTON
 * @param permissionCode 权限标识；目录节点为 null
 * @param displayOrder 同级显示顺序，正整数
 * @param enableStatus 节点自身状态编码：ENABLED/DISABLED
 * @param version 乐观锁版本号
 * @param createTime 创建时间（UTC+8 ISO 8601）
 * @param effective 节点自身及全部祖先当前均存在且启用时为 true
 */
public record MenuNodeDetails(
        long menuId,
        long parentId,
        String menuName,
        String menuType,
        String permissionCode,
        int displayOrder,
        String enableStatus,
        int version,
        String createTime,
        boolean effective) {
}
