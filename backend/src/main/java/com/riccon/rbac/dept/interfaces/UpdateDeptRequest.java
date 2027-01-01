package com.riccon.rbac.dept.interfaces;

/**
 * 编辑部门请求体（API-RBAC-005-03），字段与 UpdateDeptRequest 契约一致。
 *
 * @param parentId 上级部门标识；根部门必须为 0，非根部门不得为 0
 * @param deptName 部门名称，同一上级下唯一
 * @param displayOrder 同级显示顺序，正整数
 * @param remark 部门备注，可空
 * @param version 乐观锁版本号，必须等于当前部门 version
 */
public record UpdateDeptRequest(
        String parentId,
        String deptName,
        Integer displayOrder,
        String remark,
        Integer version) {
}
