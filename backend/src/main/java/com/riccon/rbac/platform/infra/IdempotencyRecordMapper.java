package com.riccon.rbac.platform.infra;

import java.time.LocalDateTime;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * platform_idempotency_record 表的数据访问接口，仅由平台幂等服务使用。
 */
@Mapper
public interface IdempotencyRecordMapper {

    @Select("SELECT id, interface_code AS interfaceCode, idempotency_key AS idempotencyKey, "
            + "request_hash AS requestHash, response_status AS responseStatus, "
            + "response_snapshot AS responseSnapshot, expire_time AS expireTime "
            + "FROM platform_idempotency_record "
            + "WHERE interface_code = #{interfaceCode} AND idempotency_key = #{idempotencyKey} LIMIT 1")
    IdempotencyRecordRow selectOne(
            @Param("interfaceCode") String interfaceCode, @Param("idempotencyKey") String idempotencyKey);

    @Insert("INSERT INTO platform_idempotency_record "
            + "(interface_code, idempotency_key, request_hash, response_status, response_snapshot, expire_time) "
            + "VALUES (#{interfaceCode}, #{idempotencyKey}, #{requestHash}, #{responseStatus}, "
            + "#{responseSnapshot}, #{expireTime})")
    int insert(
            @Param("interfaceCode") String interfaceCode,
            @Param("idempotencyKey") String idempotencyKey,
            @Param("requestHash") String requestHash,
            @Param("responseStatus") int responseStatus,
            @Param("responseSnapshot") String responseSnapshot,
            @Param("expireTime") LocalDateTime expireTime);

    @Delete("DELETE FROM platform_idempotency_record WHERE interface_code = #{interfaceCode} "
            + "AND idempotency_key = #{idempotencyKey} AND expire_time <= #{now}")
    int deleteExpiredByKey(
            @Param("interfaceCode") String interfaceCode,
            @Param("idempotencyKey") String idempotencyKey,
            @Param("now") LocalDateTime now);

    @Delete("DELETE FROM platform_idempotency_record WHERE expire_time < #{now} ORDER BY expire_time, id LIMIT 500")
    int deleteExpiredBatch(@Param("now") LocalDateTime now);
}
