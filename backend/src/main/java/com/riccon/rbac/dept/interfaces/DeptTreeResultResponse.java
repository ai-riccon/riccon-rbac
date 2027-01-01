package com.riccon.rbac.dept.interfaces;

import java.util.List;

/**
 * 部门树查询响应体（DeptTreeResult 契约）。
 *
 * @param depts 部门树根节点列表
 */
public record DeptTreeResultResponse(List<DeptTreeNodeResponse> depts) {
}
