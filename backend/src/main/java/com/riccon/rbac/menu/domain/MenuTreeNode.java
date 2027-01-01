package com.riccon.rbac.menu.domain;

import java.util.List;

/**
 * 菜单树层级节点：持有当前节点与已按同级排序规则排好序的子节点列表。
 */
public record MenuTreeNode(MenuNode node, List<MenuTreeNode> children) {

    public MenuTreeNode {
        children = children == null ? List.of() : List.copyOf(children);
    }
}
