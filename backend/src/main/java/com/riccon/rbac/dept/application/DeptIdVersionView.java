package com.riccon.rbac.dept.application;

/**
 * 部门新增/编辑用例返回视图，字段与 DeptIdVersion 契约一致。
 *
 * @param deptId 部门标识（十进制字符串）
 * @param version 更新后的乐观锁版本号
 */
public record DeptIdVersionView(String deptId, int version) {
}
