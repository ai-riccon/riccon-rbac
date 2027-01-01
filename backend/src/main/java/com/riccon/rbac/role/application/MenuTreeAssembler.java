package com.riccon.rbac.role.application;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.riccon.rbac.menu.api.MenuNodeDetails;

/**
 * 可见菜单与按钮树构造器：按权限集合过滤生效 MENU/BUTTON、保留生效祖先层级并按规定排序。
 */
final class MenuTreeAssembler {

    private static final String MENU_TYPE_MENU = "MENU";
    private static final String MENU_TYPE_BUTTON = "BUTTON";
    private static final Comparator<MenuNodeDetails> SIBLING_ORDER =
            Comparator.comparingInt(MenuNodeDetails::displayOrder)
                    .thenComparing(node -> node.createTime() == null ? "" : node.createTime())
                    .thenComparingLong(MenuNodeDetails::menuId);

    private MenuTreeAssembler() {
    }

    static CurrentMenusView build(
            List<MenuNodeDetails> menuNodes, boolean builtin, List<String> permissionCodes) {
        if (menuNodes == null || menuNodes.isEmpty()) {
            return new CurrentMenusView(List.of());
        }
        Map<Long, MenuNodeDetails> nodesById = new LinkedHashMap<>();
        for (MenuNodeDetails node : menuNodes) {
            if (node != null) {
                nodesById.putIfAbsent(node.menuId(), node);
            }
        }
        Set<String> codes = permissionCodes == null ? Set.of() : Set.copyOf(permissionCodes);
        Set<Long> includedIds = new HashSet<>();
        for (MenuNodeDetails node : nodesById.values()) {
            if (isVisibleSeed(node, builtin, codes)) {
                includeAncestors(node, nodesById, includedIds);
            }
        }
        if (includedIds.isEmpty()) {
            return new CurrentMenusView(List.of());
        }
        Map<Long, List<MenuNodeDetails>> childrenByParent = new HashMap<>();
        List<MenuNodeDetails> roots = new ArrayList<>();
        for (MenuNodeDetails node : nodesById.values()) {
            if (!includedIds.contains(node.menuId())) {
                continue;
            }
            if (node.parentId() == 0L) {
                roots.add(node);
            } else if (includedIds.contains(node.parentId())) {
                childrenByParent.computeIfAbsent(node.parentId(), key -> new ArrayList<>()).add(node);
            }
        }
        roots.sort(SIBLING_ORDER);
        childrenByParent.values().forEach(list -> list.sort(SIBLING_ORDER));
        List<AuthorizationMenuNodeView> views = new ArrayList<>(roots.size());
        for (MenuNodeDetails root : roots) {
            views.add(toView(root, childrenByParent, new HashSet<>()));
        }
        return new CurrentMenusView(views);
    }

    private static boolean isVisibleSeed(MenuNodeDetails node, boolean builtin, Set<String> codes) {
        if (!node.effective()) {
            return false;
        }
        if (!MENU_TYPE_MENU.equals(node.menuType()) && !MENU_TYPE_BUTTON.equals(node.menuType())) {
            return false;
        }
        String permissionCode = node.permissionCode();
        if (permissionCode == null || permissionCode.isBlank()) {
            return false;
        }
        return builtin || codes.contains(permissionCode);
    }

    private static void includeAncestors(
            MenuNodeDetails node, Map<Long, MenuNodeDetails> nodesById, Set<Long> includedIds) {
        MenuNodeDetails current = node;
        Set<Long> visited = new HashSet<>();
        while (current != null && visited.add(current.menuId())) {
            includedIds.add(current.menuId());
            if (current.parentId() == 0L) {
                return;
            }
            MenuNodeDetails parent = nodesById.get(current.parentId());
            if (parent == null || !parent.effective()) {
                return;
            }
            current = parent;
        }
    }

    private static AuthorizationMenuNodeView toView(
            MenuNodeDetails node,
            Map<Long, List<MenuNodeDetails>> childrenByParent,
            Set<Long> visiting) {
        if (!visiting.add(node.menuId())) {
            return toViewWithoutChildren(node);
        }
        List<MenuNodeDetails> children = childrenByParent.getOrDefault(node.menuId(), List.of());
        List<AuthorizationMenuNodeView> childViews = new ArrayList<>(children.size());
        for (MenuNodeDetails child : children) {
            childViews.add(toView(child, childrenByParent, visiting));
        }
        visiting.remove(node.menuId());
        return new AuthorizationMenuNodeView(
                String.valueOf(node.menuId()),
                String.valueOf(node.parentId()),
                node.menuName(),
                node.menuType(),
                node.permissionCode(),
                node.displayOrder(),
                node.enableStatus(),
                node.version(),
                node.createTime(),
                childViews);
    }

    private static AuthorizationMenuNodeView toViewWithoutChildren(MenuNodeDetails node) {
        return new AuthorizationMenuNodeView(
                String.valueOf(node.menuId()),
                String.valueOf(node.parentId()),
                node.menuName(),
                node.menuType(),
                node.permissionCode(),
                node.displayOrder(),
                node.enableStatus(),
                node.version(),
                node.createTime(),
                List.of());
    }
}
