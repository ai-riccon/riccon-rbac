package com.riccon.rbac.dept.interfaces;

/**
 * 新增部门请求体（API-RBAC-005-02），字段与 CreateDeptRequest 契约一致。
 *
 * @param parentId 上级部门标识，必须为已存在部门 ID；传 0 按 150002 拒绝
 * @param deptName 部门名称，同一上级下唯一
 * @param displayOrder 同级显示顺序，正整数
 * @param remark 部门备注，可空
 */
public record CreateDeptRequest(
        String parentId,
        String deptName,
        Integer displayOrder,
        String remark) {
}
