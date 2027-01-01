package com.riccon.rbac.dept.interfaces;

import java.util.List;

/**
 * 部门树节点响应体（DeptTreeNode 契约）。
 *
 * @param deptId 部门标识
 * @param parentId 上级部门标识，根部门为 0
 * @param deptName 部门名称
 * @param displayOrder 同级显示顺序
 * @param remark 部门备注
 * @param isRoot 是否根部门
 * @param version 乐观锁版本号
 * @param createTime 创建时间
 * @param children 下级部门列表
 */
public record DeptTreeNodeResponse(
        String deptId,
        String parentId,
        String deptName,
        int displayOrder,
        String remark,
        boolean isRoot,
        int version,
        String createTime,
        List<DeptTreeNodeResponse> children) {
}
