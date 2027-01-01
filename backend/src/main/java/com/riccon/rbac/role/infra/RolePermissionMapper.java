package com.riccon.rbac.role.infra;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * role_menu 与 role_data_scope_dept 关联表数据访问接口：全部参数化 SQL，逻辑删除使用 delete_token=id。
 */
@Mapper
public interface RolePermissionMapper {

    @Select("<script>"
            + "SELECT role_id AS roleId, dept_id AS deptId FROM role_data_scope_dept "
            + "WHERE is_deleted = 0 AND role_id IN "
            + "<foreach collection='roleIds' item='id' open='(' separator=',' close=')'>#{id}</foreach> "
            + "ORDER BY role_id, dept_id"
            + "</script>")
    List<Map<String, Object>> selectActiveDeptLinksByRoleIds(@Param("roleIds") List<Long> roleIds);

    @Select("SELECT dept_id FROM role_data_scope_dept WHERE role_id = #{roleId} AND is_deleted = 0 "
            + "ORDER BY dept_id")
    List<Long> selectActiveDeptIdsByRoleId(@Param("roleId") long roleId);

    @Select("SELECT menu_id FROM role_menu WHERE role_id = #{roleId} AND is_deleted = 0 ORDER BY menu_id")
    List<Long> selectActiveMenuIdsByRoleId(@Param("roleId") long roleId);

    @Select("<script>"
            + "SELECT role_id AS roleId, menu_id AS menuId FROM role_menu "
            + "WHERE is_deleted = 0 AND role_id IN "
            + "<foreach collection='roleIds' item='id' open='(' separator=',' close=')'>#{id}</foreach> "
            + "ORDER BY role_id, menu_id"
            + "</script>")
    List<Map<String, Object>> selectActiveMenuLinksByRoleIds(@Param("roleIds") List<Long> roleIds);

    @Update("UPDATE role_menu SET is_deleted = 1, delete_token = id, version = version + 1, "
            + "update_time = #{updateTime} WHERE role_id = #{roleId} AND is_deleted = 0")
    int logicalDeleteRoleMenusByRoleId(@Param("roleId") long roleId, @Param("updateTime") LocalDateTime updateTime);

    @Select("SELECT DISTINCT rm.role_id FROM role_menu rm "
            + "INNER JOIN role_info r ON r.id = rm.role_id AND r.is_deleted = 0 "
            + "WHERE rm.menu_id = #{menuId} AND rm.is_deleted = 0 ORDER BY rm.role_id")
    List<Long> selectActiveRoleIdsByMenuId(@Param("menuId") long menuId);

    @Update("UPDATE role_menu SET is_deleted = 1, delete_token = id, version = version + 1, "
            + "update_time = #{updateTime} WHERE menu_id = #{menuId} AND is_deleted = 0")
    int logicalDeleteRoleMenusByMenuId(
            @Param("menuId") long menuId, @Param("updateTime") LocalDateTime updateTime);

    @Insert("<script>"
            + "INSERT INTO role_menu (role_id, menu_id, version, is_deleted, delete_token, "
            + "create_time, update_time) VALUES "
            + "<foreach collection='menuIds' item='menuId' separator=','>"
            + "(#{roleId}, #{menuId}, 0, 0, 0, #{updateTime}, #{updateTime})"
            + "</foreach>"
            + "</script>")
    int insertRoleMenus(
            @Param("roleId") long roleId,
            @Param("menuIds") List<Long> menuIds,
            @Param("updateTime") LocalDateTime updateTime);

    @Update("UPDATE role_data_scope_dept SET is_deleted = 1, delete_token = id, version = version + 1, "
            + "update_time = #{updateTime} WHERE role_id = #{roleId} AND is_deleted = 0")
    int logicalDeleteDataScopeDeptsByRoleId(
            @Param("roleId") long roleId, @Param("updateTime") LocalDateTime updateTime);

    @Insert("<script>"
            + "INSERT INTO role_data_scope_dept (role_id, dept_id, version, is_deleted, delete_token, "
            + "create_time, update_time) VALUES "
            + "<foreach collection='deptIds' item='deptId' separator=','>"
            + "(#{roleId}, #{deptId}, 0, 0, 0, #{updateTime}, #{updateTime})"
            + "</foreach>"
            + "</script>")
    int insertDataScopeDepts(
            @Param("roleId") long roleId,
            @Param("deptIds") List<Long> deptIds,
            @Param("updateTime") LocalDateTime updateTime);
}
