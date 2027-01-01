package com.riccon.rbac.menu.interfaces;

import java.util.List;

/**
 * 菜单树节点响应体（API-RBAC-004 MenuTreeNode）。
 */
public record MenuTreeNodeResponse(
        String menuId,
        String parentId,
        String menuName,
        String menuType,
        String permissionCode,
        int displayOrder,
        String enableStatus,
        int version,
        String createTime,
        List<MenuTreeNodeResponse> children) {

    public MenuTreeNodeResponse {
        children = children == null ? List.of() : List.copyOf(children);
    }
}
