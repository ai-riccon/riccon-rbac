package com.riccon.rbac.auth.infra;

import java.time.LocalDateTime;
import java.util.List;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * auth_session 表数据访问接口，会话状态与最后活动时间按 version 乐观锁更新。
 */
@Mapper
public interface AuthSessionMapper {

    @Insert("INSERT INTO auth_session "
            + "(user_id, token_digest, login_time, last_active_time, source_ip, absolute_expire_time, "
            + "session_status, invalid_time, is_redis_cleanup_pending, version) "
            + "VALUES (#{userId}, #{tokenDigest}, #{loginTime}, #{lastActiveTime}, #{sourceIp}, "
            + "#{absoluteExpireTime}, #{sessionStatus}, NULL, 0, 0)")
    int insert(
            @Param("userId") long userId,
            @Param("tokenDigest") String tokenDigest,
            @Param("loginTime") LocalDateTime loginTime,
            @Param("lastActiveTime") LocalDateTime lastActiveTime,
            @Param("sourceIp") String sourceIp,
            @Param("absoluteExpireTime") LocalDateTime absoluteExpireTime,
            @Param("sessionStatus") int sessionStatus);

    @Select("SELECT id, user_id AS userId, token_digest AS tokenDigest, login_time AS loginTime, "
            + "last_active_time AS lastActiveTime, source_ip AS sourceIp, "
            + "absolute_expire_time AS absoluteExpireTime, session_status AS sessionStatus, "
            + "invalid_time AS invalidTime, is_redis_cleanup_pending AS redisCleanupPending, version "
            + "FROM auth_session WHERE token_digest = #{tokenDigest} LIMIT 1")
    AuthSessionRecord selectByTokenDigest(@Param("tokenDigest") String tokenDigest);

    @Update("UPDATE auth_session SET last_active_time = #{lastActiveTime}, version = version + 1 "
            + "WHERE id = #{id} AND version = #{version} AND session_status = 1")
    int updateLastActive(
            @Param("id") long id,
            @Param("version") int version,
            @Param("lastActiveTime") LocalDateTime lastActiveTime);

    @Update("UPDATE auth_session SET session_status = 2, invalid_time = #{invalidTime}, version = version + 1 "
            + "WHERE id = #{id} AND version = #{version} AND session_status = 1")
    int markExpired(
            @Param("id") long id,
            @Param("version") int version,
            @Param("invalidTime") LocalDateTime invalidTime);

    @Select("SELECT id, user_id AS userId, token_digest AS tokenDigest, login_time AS loginTime, "
            + "last_active_time AS lastActiveTime, source_ip AS sourceIp, "
            + "absolute_expire_time AS absoluteExpireTime, session_status AS sessionStatus, "
            + "invalid_time AS invalidTime, is_redis_cleanup_pending AS redisCleanupPending, version "
            + "FROM auth_session WHERE user_id = #{userId} AND session_status = 1 AND invalid_time IS NULL "
            + "ORDER BY id FOR UPDATE")
    List<AuthSessionRecord> selectActiveByUserIdForUpdate(@Param("userId") long userId);

    @Update("UPDATE auth_session SET session_status = #{sessionStatus}, invalid_time = #{invalidTime}, "
            + "version = version + 1 WHERE id = #{id} AND version = #{version} AND session_status = 1")
    int updateStatus(
            @Param("id") long id,
            @Param("version") int version,
            @Param("sessionStatus") int sessionStatus,
            @Param("invalidTime") LocalDateTime invalidTime);

    @Update("UPDATE auth_session SET is_redis_cleanup_pending = 1, version = version + 1 WHERE id = #{id}")
    int markRedisCleanupPending(@Param("id") long id);

    @Update("<script>UPDATE auth_session SET is_redis_cleanup_pending = 1, version = version + 1 "
            + "WHERE id IN "
            + "<foreach collection='sessionIds' item='id' open='(' separator=',' close=')'>#{id}</foreach>"
            + "</script>")
    int markRedisCleanupPendingBatch(@Param("sessionIds") List<Long> sessionIds);

    @Select("SELECT id, user_id AS userId, token_digest AS tokenDigest, login_time AS loginTime, "
            + "last_active_time AS lastActiveTime, source_ip AS sourceIp, "
            + "absolute_expire_time AS absoluteExpireTime, session_status AS sessionStatus, "
            + "invalid_time AS invalidTime, is_redis_cleanup_pending AS redisCleanupPending, version "
            + "FROM auth_session WHERE session_status = 1 AND invalid_time IS NULL "
            + "AND absolute_expire_time > #{now} ORDER BY absolute_expire_time, id LIMIT #{limit}")
    List<AuthSessionRecord> selectActiveForRebuild(
            @Param("now") LocalDateTime now, @Param("limit") int limit);
}
