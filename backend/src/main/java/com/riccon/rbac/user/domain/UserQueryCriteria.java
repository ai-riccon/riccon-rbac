package com.riccon.rbac.user.domain;

import java.util.List;

/**
 * 用户列表查询条件：包含筛选关键字、状态、有效数据范围部门集合与当前用户自可见标记。
 */
public record UserQueryCriteria(
        String loginAccountContains,
        String realNameContains,
        UserEnableStatus enableStatus,
        List<Long> allowedDeptIds,
        boolean includeSelfAllowed,
        long operatorId,
        int offset,
        int limit) {

    public UserQueryCriteria {
        allowedDeptIds = allowedDeptIds == null ? null : List.copyOf(allowedDeptIds);
    }

    public boolean hasContainsFilter() {
        return (loginAccountContains != null && !loginAccountContains.isEmpty())
                || (realNameContains != null && !realNameContains.isEmpty());
    }

    public boolean impossible() {
        return allowedDeptIds != null && allowedDeptIds.isEmpty() && !includeSelfAllowed;
    }
}
