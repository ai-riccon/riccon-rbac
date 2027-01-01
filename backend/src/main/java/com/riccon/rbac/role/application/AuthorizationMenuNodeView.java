package com.riccon.rbac.role.application;

import java.util.List;

/**
 * 当前用户可见菜单与按钮树节点出参视图。
 *
 * @param menuId 菜单节点标识
 * @param parentId 上级节点标识，根级为 0
 * @param menuName 节点名称
 * @param menuType 节点类型：DIRECTORY/MENU/BUTTON
 * @param permissionCode 权限标识；目录为 null
 * @param displayOrder 同级显示顺序
 * @param enableStatus 节点状态：ENABLED/DISABLED
 * @param version 乐观锁版本号
 * @param createTime 创建时间（UTC+8 ISO 8601）
 * @param children 子节点列表
 */
public record AuthorizationMenuNodeView(
        String menuId,
        String parentId,
        String menuName,
        String menuType,
        String permissionCode,
        int displayOrder,
        String enableStatus,
        int version,
        String createTime,
        List<AuthorizationMenuNodeView> children) {

    public AuthorizationMenuNodeView {
        children = children == null ? List.of() : List.copyOf(children);
    }
}
