package com.riccon.rbac.dept.domain;

import java.time.LocalDateTime;

/**
 * 部门树节点领域对象（仅表示未删除节点），根部门 parentId=0 且 root=true。
 *
 * @param id 部门标识
 * @param parentId 上级部门标识，根部门为 0
 * @param deptName 部门名称
 * @param displayOrder 同级显示顺序（正整数）
 * @param remark 部门备注
 * @param root 是否根部门
 * @param version 乐观锁版本号
 * @param createTime 创建时间
 */
public record DeptNode(
        long id,
        long parentId,
        String deptName,
        int displayOrder,
        String remark,
        boolean root,
        int version,
        LocalDateTime createTime) {
}
