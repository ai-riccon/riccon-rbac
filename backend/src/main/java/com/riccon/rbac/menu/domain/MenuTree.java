package com.riccon.rbac.menu.domain;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * 菜单树聚合快照：一次加载全部未删除节点后在内存构树，承载层级、类型不可变、权限标识与同级名称唯一、
 * 显示顺序正整数、删除子节点保护、循环保护与生效状态计算等业务规则。对象构造后只读，校验方法不修改状态。
 */
public class MenuTree {

    private static final Comparator<MenuNode> SIBLING_ORDER = Comparator
            .comparingInt(MenuNode::displayOrder)
            .thenComparing(MenuNode::createTime, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparingLong(MenuNode::id);

    private final Map<Long, MenuNode> nodesById;
    private final Map<Long, List<MenuNode>> childrenByParentId;

    /**
     * 构造菜单树快照并按同级排序规则组织子节点列表。
     *
     * @param nodes 全部未删除菜单节点，允许为空
     */
    public MenuTree(List<MenuNode> nodes) {
        Map<Long, MenuNode> loaded = new LinkedHashMap<>();
        if (nodes != null) {
            for (MenuNode node : nodes) {
                loaded.put(node.id(), node);
            }
        }
        this.nodesById = loaded;
        Map<Long, List<MenuNode>> grouped = new HashMap<>();
        for (MenuNode node : loaded.values()) {
            grouped.computeIfAbsent(node.parentId(), key -> new ArrayList<>()).add(node);
        }
        for (List<MenuNode> siblings : grouped.values()) {
            siblings.sort(SIBLING_ORDER);
        }
        this.childrenByParentId = grouped;
    }

    /**
     * 构建层级菜单树，根级为 parentId=0 或上级缺失的孤儿节点，同级按显示顺序、创建时间、标识升序。
     *
     * @return 根节点列表，空树返回空列表
     */
    public List<MenuTreeNode> buildTree() {
        List<MenuNode> roots = new ArrayList<>();
        for (MenuNode node : nodesById.values()) {
            if (node.parentId() == 0L || !nodesById.containsKey(node.parentId())) {
                roots.add(node);
            }
        }
        roots.sort(SIBLING_ORDER);
        List<MenuTreeNode> result = new ArrayList<>();
        Set<Long> visiting = new HashSet<>();
        for (MenuNode root : roots) {
            result.add(buildNode(root, visiting));
        }
        return result;
    }

    private MenuTreeNode buildNode(MenuNode node, Set<Long> visiting) {
        if (!visiting.add(node.id())) {
            return new MenuTreeNode(node, List.of());
        }
        List<MenuTreeNode> children = new ArrayList<>();
        for (MenuNode child : childrenOf(node.id())) {
            children.add(buildNode(child, visiting));
        }
        visiting.remove(node.id());
        return new MenuTreeNode(node, children);
    }

    /**
     * 按标识查找未删除节点。
     *
     * @param menuId 节点标识
     * @return 存在时返回节点
     */
    public Optional<MenuNode> find(long menuId) {
        return Optional.ofNullable(nodesById.get(menuId));
    }

    /**
     * 判断未删除节点是否存在。
     *
     * @param menuId 节点标识
     * @return 存在返回 true
     */
    public boolean exists(long menuId) {
        return nodesById.containsKey(menuId);
    }

    /**
     * 返回指定上级下的直接子节点，已按同级排序规则排序。
     *
     * @param parentId 上级标识
     * @return 子节点列表，无子节点返回空列表
     */
    public List<MenuNode> childrenOf(long parentId) {
        List<MenuNode> children = childrenByParentId.get(parentId);
        return children == null ? List.of() : List.copyOf(children);
    }

    /**
     * 判断候选节点是否为指定节点的自身或后代，用于禁止移动到自身或下级节点。
     *
     * @param ancestorId 祖先节点标识
     * @param candidateId 候选节点标识
     * @return 候选为自身或后代返回 true
     */
    public boolean isSelfOrDescendant(long ancestorId, long candidateId) {
        if (!nodesById.containsKey(ancestorId) || !nodesById.containsKey(candidateId)) {
            return false;
        }
        long current = candidateId;
        Set<Long> visited = new HashSet<>();
        while (visited.add(current)) {
            if (current == ancestorId) {
                return true;
            }
            MenuNode node = nodesById.get(current);
            if (node == null || node.parentId() == 0L) {
                return false;
            }
            current = node.parentId();
        }
        return false;
    }

    /**
     * 判断节点自身及全部祖先是否均存在且启用，实时按当前快照计算不缓存。
     *
     * @param menuId 节点标识
     * @return 自身及全部祖先启用返回 true
     */
    public boolean isEffective(long menuId) {
        if (menuId == 0L) {
            return false;
        }
        long currentId = menuId;
        Set<Long> visited = new HashSet<>();
        while (currentId != 0L) {
            if (!visited.add(currentId)) {
                return false;
            }
            MenuNode node = nodesById.get(currentId);
            if (node == null || !node.isSelfEnabled()) {
                return false;
            }
            currentId = node.parentId();
        }
        return true;
    }

    /**
     * 校验新增菜单节点，校验顺序固定为上级存在性与层级（parentId=0 为虚拟根级）、权限标识、同级名称与显示顺序。
     *
     * @param parentId 上级节点标识，0 为根级
     * @param menuName 节点名称
     * @param menuType 节点类型
     * @param permissionCode 权限标识，目录必须为空
     * @param displayOrder 显示顺序
     * @throws MenuRuleException 违反任一业务规则时抛出
     */
    public void validateCreate(
            long parentId, String menuName, MenuType menuType, String permissionCode, int displayOrder) {
        validateParentForCreate(parentId, menuType);
        validatePermission(menuType, permissionCode, 0L);
        validateSiblingNameUnique(parentId, menuName, 0L);
        validateDisplayOrder(displayOrder);
    }

    /**
     * 校验编辑菜单节点，顺序固定为类型不可修改、不可移动到自身或下级、上级存在性与层级、权限标识、同级名称与显示顺序。
     *
     * @param target 当前节点
     * @param parentId 目标上级标识，0 为根级
     * @param menuName 目标名称
     * @param menuType 目标类型，必须与当前类型一致
     * @param permissionCode 目标权限标识，目录必须为空
     * @param displayOrder 目标显示顺序
     * @throws MenuRuleException 违反任一业务规则时抛出
     */
    public void validateUpdate(
            MenuNode target,
            long parentId,
            String menuName,
            MenuType menuType,
            String permissionCode,
            int displayOrder) {
        if (target.menuType() != menuType) {
            throw new MenuRuleException(MenuError.MENU_TYPE_IMMUTABLE);
        }
        if (parentId != 0L && (parentId == target.id() || isSelfOrDescendant(target.id(), parentId))) {
            throw new MenuRuleException(MenuError.MOVE_TO_SELF_OR_DESCENDANT);
        }
        validateParentForCreate(parentId, menuType);
        validatePermission(menuType, permissionCode, target.id());
        validateSiblingNameUnique(parentId, menuName, target.id());
        validateDisplayOrder(displayOrder);
    }

    /**
     * 校验删除菜单节点：存在未删除子节点时拒绝。
     *
     * @param target 待删除节点
     * @throws MenuRuleException 存在子节点时抛出
     */
    public void validateDelete(MenuNode target) {
        if (!childrenOf(target.id()).isEmpty()) {
            throw new MenuRuleException(MenuError.CHILDREN_EXIST);
        }
    }

    private void validateParentForCreate(long parentId, MenuType menuType) {
        if (parentId == 0L) {
            if (menuType == MenuType.BUTTON) {
                throw new MenuRuleException(MenuError.BUTTON_PARENT_MUST_BE_MENU);
            }
            return;
        }
        MenuNode parent = nodesById.get(parentId);
        if (parent == null) {
            throw new MenuRuleException(MenuError.PARENT_NOT_FOUND);
        }
        if (parent.menuType() == MenuType.BUTTON) {
            throw new MenuRuleException(MenuError.BUTTON_CANNOT_HAVE_CHILDREN);
        }
        if (menuType == MenuType.BUTTON) {
            if (parent.menuType() != MenuType.MENU) {
                throw new MenuRuleException(MenuError.BUTTON_PARENT_MUST_BE_MENU);
            }
            return;
        }
        if (parent.menuType() != MenuType.DIRECTORY) {
            throw new MenuRuleException(MenuError.HIERARCHY_MISMATCH);
        }
    }

    private void validatePermission(MenuType menuType, String permissionCode, long excludeId) {
        if (menuType == MenuType.DIRECTORY) {
            if (permissionCode != null) {
                throw new MenuRuleException(MenuError.DIRECTORY_PERMISSION_NOT_ALLOWED);
            }
            return;
        }
        if (permissionCode == null || permissionCode.isBlank()) {
            throw new MenuRuleException(MenuError.PERMISSION_CODE_REQUIRED);
        }
        for (MenuNode node : nodesById.values()) {
            if (node.id() != excludeId && permissionCode.equals(node.permissionCode())) {
                throw new MenuRuleException(MenuError.PERMISSION_CODE_EXISTS);
            }
        }
    }

    private void validateSiblingNameUnique(long parentId, String menuName, long excludeId) {
        for (MenuNode node : nodesById.values()) {
            if (node.id() != excludeId
                    && node.parentId() == parentId
                    && node.menuName().equals(menuName)) {
                throw new MenuRuleException(MenuError.SIBLING_NAME_EXISTS);
            }
        }
    }

    private void validateDisplayOrder(int displayOrder) {
        if (displayOrder <= 0) {
            throw new MenuRuleException(MenuError.DISPLAY_ORDER_NOT_POSITIVE);
        }
    }
}
