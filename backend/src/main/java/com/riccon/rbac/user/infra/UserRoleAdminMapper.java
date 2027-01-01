package com.riccon.rbac.user.infra;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * user_role 关联表数据访问 Mapper：逻辑替换与删除用户清理均采用 delete_token=id。
 */
@Mapper
public interface UserRoleAdminMapper {

    @Select("SELECT role_id FROM user_role WHERE user_id = #{userId} AND is_deleted = 0 ORDER BY role_id")
    List<Long> selectRoleIdsByUserId(@Param("userId") long userId);

    @Select("<script>SELECT user_id AS userId, role_id AS roleId FROM user_role "
            + "WHERE is_deleted = 0 AND user_id IN "
            + "<foreach collection='userIds' item='id' open='(' separator=',' close=')'>#{id}</foreach> "
            + "ORDER BY user_id, role_id</script>")
    List<Map<String, Object>> selectRoleLinksByUserIds(@Param("userIds") List<Long> userIds);

    @Update("UPDATE user_role SET is_deleted = 1, delete_token = id, version = version + 1, "
            + "update_time = #{updateTime} WHERE user_id = #{userId} AND is_deleted = 0")
    int logicalDeleteByUserId(@Param("userId") long userId, @Param("updateTime") LocalDateTime updateTime);

    @Insert("<script>INSERT INTO user_role (user_id, role_id, version, is_deleted, delete_token, "
            + "create_time, update_time) VALUES "
            + "<foreach collection='roleIds' item='roleId' separator=','>"
            + "(#{userId}, #{roleId}, 0, 0, 0, #{updateTime}, #{updateTime})</foreach></script>")
    int insertRoles(
            @Param("userId") long userId,
            @Param("roleIds") List<Long> roleIds,
            @Param("updateTime") LocalDateTime updateTime);

    @Update("UPDATE user_role SET user_id = 0, role_id = 0, is_deleted = 1, delete_token = id, "
            + "version = version + 1, update_time = #{updateTime} WHERE user_id = #{userId} AND is_deleted = 0")
    int clearByUserDelete(@Param("userId") long userId, @Param("updateTime") LocalDateTime updateTime);
}
