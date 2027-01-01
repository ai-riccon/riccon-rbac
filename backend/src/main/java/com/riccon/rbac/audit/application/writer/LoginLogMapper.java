package com.riccon.rbac.audit.application.writer;

import java.time.LocalDateTime;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * audit_login_log 表只追加写入 Mapper，仅提供 INSERT 能力。
 */
@Mapper
public interface LoginLogMapper {

    @Insert("INSERT INTO audit_login_log "
            + "(id, operate_time, login_account, event_type, source_ip, result_status, failure_reason, "
            + "operator_id, operator_account) VALUES (#{id}, #{operateTime}, #{loginAccount}, #{eventType}, "
            + "#{sourceIp}, #{resultStatus}, #{failureReason}, #{operatorId}, #{operatorAccount})")
    int insert(
            @Param("id") long id,
            @Param("operateTime") LocalDateTime operateTime,
            @Param("loginAccount") String loginAccount,
            @Param("eventType") int eventType,
            @Param("sourceIp") String sourceIp,
            @Param("resultStatus") int resultStatus,
            @Param("failureReason") String failureReason,
            @Param("operatorId") long operatorId,
            @Param("operatorAccount") String operatorAccount);
}
