package com.riccon.rbac.menu.application;

import java.util.List;

/**
 * 菜单树查询结果 DTO，字段与 API-RBAC-004 MenuTreeResult 契约一致。
 */
public record MenuTreeView(List<MenuTreeNodeView> menus) {

    public MenuTreeView {
        menus = menus == null ? List.of() : List.copyOf(menus);
    }
}
