package com.riccon.rbac.auth.infra;

import java.time.LocalDateTime;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * auth_credential 表数据访问接口，更新均以主键加 version 乐观锁条件执行。
 */
@Mapper
public interface AuthCredentialMapper {

    @Select("SELECT id, user_id AS userId, password_hash AS passwordHash, "
            + "password_changed_time AS passwordChangedTime, "
            + "failed_attempt_count AS failedAttemptCount, lock_until_time AS lockUntilTime, "
            + "is_password_change_required AS passwordChangeRequired, version "
            + "FROM auth_credential WHERE user_id = #{userId} LIMIT 1")
    AuthCredentialRecord selectByUserId(@Param("userId") long userId);

    @Update("UPDATE auth_credential SET failed_attempt_count = #{failedAttemptCount}, version = version + 1 "
            + "WHERE id = #{id} AND version = #{version}")
    int updateFailedCount(
            @Param("id") long id,
            @Param("version") int version,
            @Param("failedAttemptCount") int failedAttemptCount);

    @Update("UPDATE auth_credential SET failed_attempt_count = #{failedAttemptCount}, "
            + "lock_until_time = NULL, version = version + 1 WHERE id = #{id} AND version = #{version}")
    int updateFailedCountAndClearLock(
            @Param("id") long id,
            @Param("version") int version,
            @Param("failedAttemptCount") int failedAttemptCount);

    @Update("UPDATE auth_credential SET failed_attempt_count = #{failedAttemptCount}, "
            + "lock_until_time = #{lockUntilTime}, version = version + 1 "
            + "WHERE id = #{id} AND version = #{version}")
    int updateFailedCountAndLock(
            @Param("id") long id,
            @Param("version") int version,
            @Param("failedAttemptCount") int failedAttemptCount,
            @Param("lockUntilTime") LocalDateTime lockUntilTime);

    @Update("UPDATE auth_credential SET failed_attempt_count = 0, lock_until_time = NULL, "
            + "version = version + 1 WHERE id = #{id} AND version = #{version}")
    int resetFailureState(@Param("id") long id, @Param("version") int version);

    @Update("UPDATE auth_credential SET password_hash = #{passwordHash}, "
            + "password_changed_time = #{changedTime}, failed_attempt_count = 0, lock_until_time = NULL, "
            + "is_password_change_required = #{changeRequired}, version = version + 1 "
            + "WHERE id = #{id} AND version = #{version}")
    int updatePassword(
            @Param("id") long id,
            @Param("version") int version,
            @Param("passwordHash") String passwordHash,
            @Param("changedTime") LocalDateTime changedTime,
            @Param("changeRequired") int changeRequired);
}
