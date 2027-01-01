package com.riccon.rbac.role.domain;

/**
 * 部门被角色自定义数据范围引用校验仓储接口：仅访问 MOD-ROLE 自有的 role_data_scope_dept。
 */
public interface DeptDataScopeReferenceRepository {

    /**
     * 统计指定部门的未删除角色自定义数据范围引用数。
     *
     * @param deptId 部门标识
     * @return 未删除引用数
     */
    long countActiveReferencesByDeptId(long deptId);
}
