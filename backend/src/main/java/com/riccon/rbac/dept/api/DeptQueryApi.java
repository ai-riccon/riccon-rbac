package com.riccon.rbac.dept.api;

import java.util.Collection;
import java.util.List;
import java.util.Map;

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

    /**
     * 按部门标识集合批量查询未删除部门名称。
     *
     * @param deptIds 部门标识集合
     * @return 部门标识到名称的映射，不存在的部门不返回
     */
    Map<Long, String> findActiveDeptNames(Collection<Long> deptIds);
}
