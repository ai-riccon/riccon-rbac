package com.riccon.rbac.dept.domain;

import java.util.List;

/**
 * 部门树领域结构：节点与已排序的下级节点列表。
 *
 * @param node 当前节点
 * @param children 按显示顺序、创建时间、部门标识升序排列的下级节点
 */
public record DeptTreeNode(DeptNode node, List<DeptTreeNode> children) {
}
