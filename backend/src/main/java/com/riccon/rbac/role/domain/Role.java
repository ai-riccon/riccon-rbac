package com.riccon.rbac.role.domain;

import java.time.LocalDateTime;

/**
 * 角色聚合根值对象：表达 role_info 一行业务语义，包含内置保护标记、状态与数据范围类型。
 */
public record Role(
        long id,
        String roleName,
        String roleCode,
        RoleEnableStatus enableStatus,
        DataScopeType dataScopeType,
        String remark,
        boolean builtin,
        int version,
        LocalDateTime createTime) {
}
