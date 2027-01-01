package com.riccon.rbac.menu.application;

import java.util.List;

/**
 * 菜单树节点出参 DTO，字段与 API-RBAC-004 MenuTreeNode 契约一致。
 */
public record MenuTreeNodeView(
        String menuId,
        String parentId,
        String menuName,
        String menuType,
        String permissionCode,
        int displayOrder,
        String enableStatus,
        int version,
        String createTime,
        List<MenuTreeNodeView> children) {

    public MenuTreeNodeView {
        children = children == null ? List.of() : List.copyOf(children);
    }
}
