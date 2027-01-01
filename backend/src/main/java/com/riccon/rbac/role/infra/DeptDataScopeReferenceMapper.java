package com.riccon.rbac.role.infra;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * MOD-ROLE 部门自定义数据范围引用校验只读 Mapper：仅按 dept_id 统计未删除 role_data_scope_dept。
 */
@Mapper
public interface DeptDataScopeReferenceMapper {

    /**
     * 统计指定部门的未删除角色自定义数据范围引用数。
     *
     * @param deptId 部门标识
     * @return 未删除引用数
     */
    @Select("SELECT COUNT(*) FROM role_data_scope_dept WHERE dept_id = #{deptId} AND is_deleted = 0")
    long countActiveReferencesByDeptId(@Param("deptId") long deptId);
}
