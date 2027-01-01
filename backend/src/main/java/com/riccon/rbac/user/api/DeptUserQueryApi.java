package com.riccon.rbac.user.api;

/**
 * IF-USER-11 部门归属用户校验公开应用接口：供 MOD-DEPT 删除部门前置校验调用。
 */
public interface DeptUserQueryApi {

    /**
     * 判断部门下是否存在未删除的归属用户。
     *
     * @param deptId 部门标识
     * @return 存在归属用户时返回 true；部门标识非正或不存在未删除归属用户时返回 false
     */
    boolean existsActiveUserByDeptId(long deptId);
}
