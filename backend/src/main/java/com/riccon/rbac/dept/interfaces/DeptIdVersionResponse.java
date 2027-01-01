package com.riccon.rbac.dept.interfaces;

/**
 * 部门新增/编辑响应体（DeptIdVersion 契约）。
 *
 * @param deptId 部门标识
 * @param version 更新后的乐观锁版本号
 */
public record DeptIdVersionResponse(String deptId, int version) {
}
