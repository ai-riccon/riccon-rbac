package com.riccon.rbac.dept.api;

import java.util.List;

/**
 * IF-DEPT-05 部门层级与子树公开应用接口，供 MOD-USER 校验归属部门与 MOD-ROLE 展开数据范围。
 */
public interface DeptQueryApi {

    /**
     * 判断指定部门是否存在且未删除。
     *
     * @param deptId 部门标识
     * @return 存在且未删除返回 true
     */
    boolean existsActive(long deptId);

    /**
     * 判断候选部门是否为指定部门的自身或后代部门。
     *
     * @param ancestorDeptId 祖先部门标识
     * @param deptId 候选部门标识
     * @return 两者均存在且候选位于祖先自身或子树内返回 true
     */
    boolean isSelfOrDescendant(long ancestorDeptId, long deptId);

    /**
     * 查询本部门及全部下级部门的标识列表（含自身）。
     *
     * @param deptId 部门标识
     * @return 本部门与全部后代部门标识列表，部门不存在返回空列表
     */
    List<Long> listSelfAndDescendantIds(long deptId);
}
