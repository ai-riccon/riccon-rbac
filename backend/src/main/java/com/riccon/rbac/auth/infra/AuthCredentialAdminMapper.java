package com.riccon.rbac.auth.infra;

import java.time.LocalDateTime;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * auth_credential 凭证管理 Mapper：参数化 SQL、显式列，支持新增/重置/物理清除。
 */
@Mapper
public interface AuthCredentialAdminMapper {

    @Insert("INSERT INTO auth_credential "
            + "(user_id, password_hash, password_changed_time, failed_attempt_count, lock_until_time, "
            + "is_password_change_required, version) "
            + "VALUES (#{userId}, #{passwordHash}, #{changedTime}, 0, NULL, #{changeRequired}, 0)")
    int insert(
            @Param("userId") long userId,
            @Param("passwordHash") String passwordHash,
            @Param("changedTime") LocalDateTime changedTime,
            @Param("changeRequired") int changeRequired);

    @Update("UPDATE auth_credential SET password_hash = #{passwordHash}, "
            + "password_changed_time = #{changedTime}, failed_attempt_count = 0, lock_until_time = NULL, "
            + "is_password_change_required = #{changeRequired}, version = version + 1 "
            + "WHERE user_id = #{userId}")
    int resetPassword(
            @Param("userId") long userId,
            @Param("passwordHash") String passwordHash,
            @Param("changedTime") LocalDateTime changedTime,
            @Param("changeRequired") int changeRequired);

    @Delete("DELETE FROM auth_credential WHERE user_id = #{userId}")
    int deleteByUserId(@Param("userId") long userId);
}
