package com.riccon.rbac.role.api;

/**
 * IF-ROLE-14 部门被角色自定义数据范围引用校验公开应用接口：供 MOD-DEPT 删除部门前置校验调用。
 */
public interface DeptDataScopeReferenceApi {

    /**
     * 判断部门是否被任何未删除的角色自定义数据范围引用。
     *
     * @param deptId 部门标识
     * @return 存在未删除的数据范围引用时返回 true；部门标识非正或不存在引用时返回 false
     */
    boolean existsActiveReferenceByDeptId(long deptId);
}
