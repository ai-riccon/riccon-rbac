package com.riccon.rbac.user.infra;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * MOD-USER 部门归属用户校验只读 Mapper：仅按 dept_id 统计未删除 user_account。
 */
@Mapper
public interface DeptUserQueryMapper {

    /**
     * 统计指定部门下未删除的归属用户数。
     *
     * @param deptId 部门标识
     * @return 未删除归属用户数
     */
    @Select("SELECT COUNT(*) FROM user_account WHERE dept_id = #{deptId} AND is_deleted = 0")
    long countActiveUsersByDeptId(@Param("deptId") long deptId);
}
