package com.riccon.rbac.role.application;

import java.util.List;

/**
 * 当前用户可见菜单与按钮树出参视图。
 *
 * @param menus 可见菜单树根节点列表
 */
public record CurrentMenusView(List<AuthorizationMenuNodeView> menus) {

    public CurrentMenusView {
        menus = menus == null ? List.of() : List.copyOf(menus);
    }
}
