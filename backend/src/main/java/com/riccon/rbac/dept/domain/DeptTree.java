package com.riccon.rbac.dept.domain;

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
 * 部门树聚合视图与领域规则：一次加载全部未删除节点后在内存构树、排序、校验层级不变量与子树查询。
 * 该对象为值语义快照，不持有可变状态；所有校验在构造时的节点快照上执行。
 */
public class DeptTree {

    private static final Comparator<DeptNode> SIBLING_ORDER = Comparator
            .comparingInt(DeptNode::displayOrder)
            .thenComparing(DeptNode::createTime, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparingLong(DeptNode::id);

    private final Map<Long, DeptNode> nodesById;
    private final Map<Long, List<DeptNode>> childrenByParentId;

    /**
     * 基于未删除部门节点列表构建部门树快照，同级节点按显示顺序、创建时间、部门标识升序排列。
     *
     * @param nodes 未删除部门节点列表，允许为空
     */
    public DeptTree(List<DeptNode> nodes) {
        Map<Long, DeptNode> loaded = new LinkedHashMap<>();
        if (nodes != null) {
            for (DeptNode node : nodes) {
                loaded.put(node.id(), node);
            }
        }
        this.nodesById = loaded;
        Map<Long, List<DeptNode>> grouped = new HashMap<>();
        for (DeptNode node : loaded.values()) {
            grouped.computeIfAbsent(node.parentId(), key -> new ArrayList<>()).add(node);
        }
        for (List<DeptNode> siblings : grouped.values()) {
            siblings.sort(SIBLING_ORDER);
        }
        this.childrenByParentId = grouped;
    }

    /**
     * 返回按层级组织的部门树根节点列表（含根部门或上级缺失的顶层节点），同级已稳定排序。
     *
     * @return 顶层节点列表，空树返回空列表
     */
    public List<DeptTreeNode> buildTree() {
        List<DeptNode> topLevel = new ArrayList<>();
        for (DeptNode node : nodesById.values()) {
            if (node.parentId() == 0L || !nodesById.containsKey(node.parentId())) {
                topLevel.add(node);
            }
        }
        topLevel.sort(SIBLING_ORDER);
        List<DeptTreeNode> result = new ArrayList<>();
        Set<Long> visiting = new HashSet<>();
        for (DeptNode node : topLevel) {
            result.add(buildNode(node, visiting));
        }
        return result;
    }

    private DeptTreeNode buildNode(DeptNode node, Set<Long> visiting) {
        if (!visiting.add(node.id())) {
            return new DeptTreeNode(node, List.of());
        }
        List<DeptTreeNode> children = new ArrayList<>();
        for (DeptNode child : childrenOf(node.id())) {
            children.add(buildNode(child, visiting));
        }
        visiting.remove(node.id());
        return new DeptTreeNode(node, children);
    }

    /**
     * 按部门标识查找未删除节点。
     *
     * @param deptId 部门标识
     * @return 存在的部门节点
     */
    public Optional<DeptNode> find(long deptId) {
        return Optional.ofNullable(nodesById.get(deptId));
    }

    /**
     * 判断未删除部门节点是否存在。
     *
     * @param deptId 部门标识
     * @return 存在返回 true
     */
    public boolean exists(long deptId) {
        return nodesById.containsKey(deptId);
    }

    /**
     * 返回指定上级下的直属下级节点，已按同级排序规则排序。
     *
     * @param parentId 上级部门标识
     * @return 直属下级列表，无下级返回空列表
     */
    public List<DeptNode> childrenOf(long parentId) {
        List<DeptNode> siblings = childrenByParentId.get(parentId);
        return siblings == null ? List.of() : List.copyOf(siblings);
    }

    /**
     * 判断候选部门是否为指定祖先部门自身或其后代（基于当前未删除节点快照）。
     *
     * @param ancestorId 祖先部门标识
     * @param deptId 候选部门标识
     * @return 候选存在且位于祖先自身或子树内返回 true
     */
    public boolean isSelfOrDescendant(long ancestorId, long deptId) {
        if (!nodesById.containsKey(ancestorId) || !nodesById.containsKey(deptId)) {
            return false;
        }
        long current = deptId;
        Set<Long> visited = new HashSet<>();
        while (visited.add(current)) {
            if (current == ancestorId) {
                return true;
            }
            DeptNode node = nodesById.get(current);
            if (node == null || node.parentId() == 0L) {
                return false;
            }
            current = node.parentId();
        }
        return false;
    }

    /**
     * 查询本部门及全部下级部门标识（含自身，按父节点优先的深度优先顺序）。
     *
     * @param deptId 部门标识
     * @return 部门标识列表，部门不存在返回空列表
     */
    public List<Long> selfAndDescendantIds(long deptId) {
        DeptNode target = nodesById.get(deptId);
        if (target == null) {
            return List.of();
        }
        List<Long> result = new ArrayList<>();
        collectSubtree(target, result, new HashSet<>());
        return result;
    }

    private void collectSubtree(DeptNode node, List<Long> result, Set<Long> visited) {
        if (!visited.add(node.id())) {
            return;
        }
        result.add(node.id());
        for (DeptNode child : childrenOf(node.id())) {
            collectSubtree(child, result, visited);
        }
    }

    /**
     * 校验新增部门规则：上级存在（parentId 不得为 0 或指向不存在部门）、同级名称唯一、显示顺序为正整数。
     *
     * @param parentId 上级部门标识
     * @param deptName 部门名称
     * @param displayOrder 显示顺序
     */
    public void validateCreate(long parentId, String deptName, int displayOrder) {
        if (parentId <= 0L || !exists(parentId)) {
            throw new DeptRuleException(DeptError.PARENT_NOT_FOUND);
        }
        validateSiblingNameUnique(parentId, deptName, 0L);
        validateDisplayOrder(displayOrder);
    }

    /**
     * 校验编辑部门规则与固定判定顺序：根部门保护、非根禁止无上级、移动不成环、上级存在、同级名称唯一、正整数顺序。
     *
     * @param target 当前部门节点
     * @param parentId 目标上级部门标识
     * @param deptName 目标部门名称
     * @param displayOrder 目标显示顺序
     */
    public void validateUpdate(DeptNode target, long parentId, String deptName, int displayOrder) {
        if (target.root() && parentId != 0L) {
            throw new DeptRuleException(DeptError.ROOT_PARENT_CHANGE_FORBIDDEN);
        }
        if (!target.root() && parentId == 0L) {
            throw new DeptRuleException(DeptError.PARENT_NOT_FOUND);
        }
        if (!target.root()) {
            if (parentId == target.id() || isSelfOrDescendant(target.id(), parentId)) {
                throw new DeptRuleException(DeptError.MOVE_TO_SELF_OR_DESCENDANT);
            }
            if (!exists(parentId)) {
                throw new DeptRuleException(DeptError.PARENT_NOT_FOUND);
            }
        }
        validateSiblingNameUnique(parentId, deptName, target.id());
        validateDisplayOrder(displayOrder);
    }

    /**
     * 校验删除部门基础保护：根部门不可删除、存在下级部门不可删除。
     *
     * @param target 待删除部门节点
     */
    public void validateDelete(DeptNode target) {
        if (target.root()) {
            throw new DeptRuleException(DeptError.ROOT_DELETE_FORBIDDEN);
        }
        if (!childrenOf(target.id()).isEmpty()) {
            throw new DeptRuleException(DeptError.CHILDREN_EXIST);
        }
    }

    private void validateSiblingNameUnique(long parentId, String deptName, long excludeId) {
        for (DeptNode node : nodesById.values()) {
            if (node.id() != excludeId
                    && node.parentId() == parentId
                    && node.deptName().equals(deptName)) {
                throw new DeptRuleException(DeptError.DUPLICATE_SIBLING_NAME);
            }
        }
    }

    private void validateDisplayOrder(int displayOrder) {
        if (displayOrder <= 0) {
            throw new DeptRuleException(DeptError.DISPLAY_ORDER_NOT_POSITIVE);
        }
    }
}
