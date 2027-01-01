package com.riccon.rbac.user.infra;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * MOD-USER 角色关联用户统计最小只读 Mapper，仅访问 user_role 表（is_deleted=0 未删除关联）。
 */
@Mapper
public interface UserRoleQueryMapper {

    @Select("SELECT COUNT(*) FROM user_role WHERE role_id = #{roleId} AND is_deleted = 0")
    long countActiveUsersByRoleId(@Param("roleId") long roleId);

    @Select("<script>"
            + "SELECT role_id AS roleId, COUNT(*) AS userCount FROM user_role "
            + "WHERE is_deleted = 0 AND role_id IN "
            + "<foreach collection='roleIds' item='id' open='(' separator=',' close=')'>#{id}</foreach> "
            + "GROUP BY role_id"
            + "</script>")
    List<Map<String, Object>> countActiveUsersByRoleIds(@Param("roleIds") List<Long> roleIds);
}
