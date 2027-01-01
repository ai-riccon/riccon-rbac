package com.riccon.rbac.role.application.permission;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * MOD-ROLE 最小权限求值 Mapper，仅访问本模块独占的 role_info 与 role_menu 表。
 */
@Mapper
public interface PermissionQueryMapper {

    @Select("<script>"
            + "SELECT id AS roleId, is_builtin AS builtin, enable_status AS enableStatus "
            + "FROM role_info WHERE is_deleted = 0 AND id IN "
            + "<foreach collection='roleIds' item='id' open='(' separator=',' close=')'>#{id}</foreach>"
            + "</script>")
    List<Map<String, Object>> selectRoles(@Param("roleIds") Collection<Long> roleIds);

    @Select("<script>"
            + "SELECT COUNT(*) FROM role_menu WHERE is_deleted = 0 AND role_id IN "
            + "<foreach collection='roleIds' item='id' open='(' separator=',' close=')'>#{id}</foreach> "
            + "AND menu_id IN "
            + "<foreach collection='menuIds' item='id' open='(' separator=',' close=')'>#{id}</foreach>"
            + "</script>")
    int countRoleMenuLinks(
            @Param("roleIds") Collection<Long> roleIds, @Param("menuIds") Collection<Long> menuIds);
}
