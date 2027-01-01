package com.riccon.rbac.dept.api;

/**
 * IF-DEPT-06 根部门确保结果。
 *
 * @param deptId 根部门标识
 * @param deptName 根部门名称
 * @param version 根部门当前版本号
 * @param created 本次调用是否新建根部门
 */
public record DeptRootInfo(long deptId, String deptName, int version, boolean created) {
}
