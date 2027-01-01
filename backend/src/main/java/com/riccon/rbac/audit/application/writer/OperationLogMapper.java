package com.riccon.rbac.audit.application.writer;

import java.time.LocalDateTime;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * audit_operation_log 表只追加写入 Mapper，仅提供 INSERT 能力。
 */
@Mapper
public interface OperationLogMapper {

    @Insert("INSERT INTO audit_operation_log "
            + "(id, operate_time, operator_id, operator_account, source_ip, module_type, operation_type, "
            + "target_type, target_id, target_name, result_status, change_before, change_after, extra_info, "
            + "failure_reason) VALUES (#{id}, #{operateTime}, #{operatorId}, #{operatorAccount}, #{sourceIp}, "
            + "#{moduleType}, #{operationType}, #{targetType}, #{targetId}, #{targetName}, #{resultStatus}, "
            + "#{changeBefore}, #{changeAfter}, #{extraInfo}, #{failureReason})")
    int insert(
            @Param("id") long id,
            @Param("operateTime") LocalDateTime operateTime,
            @Param("operatorId") long operatorId,
            @Param("operatorAccount") String operatorAccount,
            @Param("sourceIp") String sourceIp,
            @Param("moduleType") int moduleType,
            @Param("operationType") int operationType,
            @Param("targetType") int targetType,
            @Param("targetId") String targetId,
            @Param("targetName") String targetName,
            @Param("resultStatus") int resultStatus,
            @Param("changeBefore") String changeBefore,
            @Param("changeAfter") String changeAfter,
            @Param("extraInfo") String extraInfo,
            @Param("failureReason") String failureReason);
}
