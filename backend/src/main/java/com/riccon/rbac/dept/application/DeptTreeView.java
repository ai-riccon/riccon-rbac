package com.riccon.rbac.dept.application;

import java.util.List;

/**
 * 部门树查询用例返回视图，字段与 DeptTreeResult 契约一致。
 *
 * @param depts 部门树根节点列表
 */
public record DeptTreeView(List<DeptTreeNodeView> depts) {
}
