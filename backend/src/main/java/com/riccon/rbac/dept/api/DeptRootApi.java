package com.riccon.rbac.dept.api;

/**
 * IF-DEPT-06 根部门初始化确保公开应用接口，供 MOD-USER 幂等初始化调用，不暴露 HTTP。
 */
public interface DeptRootApi {

    /**
     * 幂等创建或校验根部门（is_root=1）：已存在未删除根部门时校验并返回，不新增；不存在时创建根部门。
     *
     * @param rootDeptName 根部门名称，空白时使用默认名称「根部门」
     * @return 根部门标识、名称、版本与本次是否新建
     */
    DeptRootInfo ensureRootDepartment(String rootDeptName);
}
