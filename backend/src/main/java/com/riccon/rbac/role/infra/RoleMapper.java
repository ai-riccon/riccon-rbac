package com.riccon.rbac.role.infra;

import java.time.LocalDateTime;
import java.util.List;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * role_info 数据访问接口：全部 SQL 参数化、显式列名，仅访问本模块独占表。
 */
@Mapper
public interface RoleMapper {

    String COLUMNS = "id, role_name AS roleName, role_code AS roleCode, "
            + "enable_status AS enableStatus, data_scope_type AS dataScopeType, remark, "
            + "is_builtin AS builtin, version, is_deleted AS isDeleted, delete_token AS deleteToken, "
            + "create_time AS createTime, update_time AS updateTime";

    String PAGE_CONDITION = "WHERE is_deleted = 0 "
            + "<if test='roleName != null'> AND role_name = #{roleName}</if> "
            + "<if test='roleCode != null'> AND role_code = #{roleCode}</if> "
            + "<if test='enableStatus != null'> AND enable_status = #{enableStatus}</if>";

    @Select("<script>SELECT COUNT(*) FROM role_info " + PAGE_CONDITION + "</script>")
    long countActive(
            @Param("roleName") String roleName,
            @Param("roleCode") String roleCode,
            @Param("enableStatus") Integer enableStatus);

    @Select("<script>SELECT " + COLUMNS + " FROM role_info " + PAGE_CONDITION
            + " ORDER BY create_time DESC, id DESC LIMIT #{limit} OFFSET #{offset}</script>")
    List<RoleRecord> selectActivePage(
            @Param("roleName") String roleName,
            @Param("roleCode") String roleCode,
            @Param("enableStatus") Integer enableStatus,
            @Param("offset") int offset,
            @Param("limit") int limit);

    @Select("SELECT " + COLUMNS + " FROM role_info WHERE id = #{roleId} AND is_deleted = 0 LIMIT 1")
    RoleRecord selectActiveById(@Param("roleId") long roleId);

    @Select("<script>SELECT " + COLUMNS + " FROM role_info WHERE is_deleted = 0 AND id IN "
            + "<foreach collection='roleIds' item='roleId' open='(' separator=',' close=')'>#{roleId}</foreach>"
            + " ORDER BY id</script>")
    List<RoleRecord> selectActiveByIds(@Param("roleIds") List<Long> roleIds);

    @Select("<script>SELECT COUNT(*) FROM role_info WHERE is_deleted = 0 AND role_name = #{roleName}"
            + "<if test='excludeRoleId != null'> AND id != #{excludeRoleId}</if></script>")
    int countActiveByName(@Param("roleName") String roleName, @Param("excludeRoleId") Long excludeRoleId);

    @Select("<script>SELECT COUNT(*) FROM role_info WHERE is_deleted = 0 AND role_code = #{roleCode}"
            + "<if test='excludeRoleId != null'> AND id != #{excludeRoleId}</if></script>")
    int countActiveByCode(@Param("roleCode") String roleCode, @Param("excludeRoleId") Long excludeRoleId);

    @Insert("INSERT INTO role_info (role_name, role_code, enable_status, data_scope_type, remark, "
            + "is_builtin, version, is_deleted, delete_token, create_time, update_time) "
            + "VALUES (#{roleName}, #{roleCode}, #{enableStatus}, #{dataScopeType}, #{remark}, "
            + "#{builtin}, 0, 0, 0, #{createTime}, #{updateTime})")
    @Options(useGeneratedKeys = true, keyProperty = "id", keyColumn = "id")
    int insert(RoleRecord record);

    @Update("UPDATE role_info SET role_name = #{roleName}, remark = #{remark}, "
            + "version = version + 1, update_time = #{updateTime} "
            + "WHERE id = #{roleId} AND version = #{expectedVersion} AND is_deleted = 0")
    int updateInfo(
            @Param("roleId") long roleId,
            @Param("expectedVersion") int expectedVersion,
            @Param("roleName") String roleName,
            @Param("remark") String remark,
            @Param("updateTime") LocalDateTime updateTime);

    @Update("UPDATE role_info SET enable_status = #{enableStatus}, version = version + 1, "
            + "update_time = #{updateTime} "
            + "WHERE id = #{roleId} AND version = #{expectedVersion} AND is_deleted = 0")
    int updateStatus(
            @Param("roleId") long roleId,
            @Param("expectedVersion") int expectedVersion,
            @Param("enableStatus") int enableStatus,
            @Param("updateTime") LocalDateTime updateTime);

    @Update("UPDATE role_info SET data_scope_type = #{dataScopeType}, version = version + 1, "
            + "update_time = #{updateTime} "
            + "WHERE id = #{roleId} AND version = #{expectedVersion} AND is_deleted = 0")
    int updateDataScope(
            @Param("roleId") long roleId,
            @Param("expectedVersion") int expectedVersion,
            @Param("dataScopeType") int dataScopeType,
            @Param("updateTime") LocalDateTime updateTime);

    @Update("UPDATE role_info SET version = version + 1, update_time = #{updateTime} "
            + "WHERE id = #{roleId} AND version = #{expectedVersion} AND is_deleted = 0")
    int updateVersion(
            @Param("roleId") long roleId,
            @Param("expectedVersion") int expectedVersion,
            @Param("updateTime") LocalDateTime updateTime);

    @Update("<script>UPDATE role_info SET version = version + 1, update_time = #{updateTime} "
            + "WHERE is_deleted = 0 AND id IN "
            + "<foreach collection='roleIds' item='roleId' open='(' separator=',' close=')'>#{roleId}</foreach>"
            + "</script>")
    int incrementVersionByIds(
            @Param("roleIds") List<Long> roleIds, @Param("updateTime") LocalDateTime updateTime);

    @Update("UPDATE role_info SET is_deleted = 1, delete_token = id, version = version + 1, "
            + "update_time = #{updateTime} "
            + "WHERE id = #{roleId} AND version = #{expectedVersion} AND is_deleted = 0")
    int logicalDelete(
            @Param("roleId") long roleId,
            @Param("expectedVersion") int expectedVersion,
            @Param("updateTime") LocalDateTime updateTime);
}
