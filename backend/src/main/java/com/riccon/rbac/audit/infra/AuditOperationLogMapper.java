package com.riccon.rbac.audit.infra;

import java.time.LocalDateTime;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * audit_operation_log 只读查询 Mapper：全部 SQL 参数化、显式列名，仅访问本模块独占表。
 */
@Mapper
public interface AuditOperationLogMapper {

    String COLUMNS = "id, operate_time AS operateTime, operator_id AS operatorId, "
            + "operator_account AS operatorAccount, source_ip AS sourceIp, module_type AS moduleType, "
            + "operation_type AS operationType, target_type AS targetType, target_id AS targetId, "
            + "target_name AS targetName, result_status AS resultStatus, change_before AS changeBefore, "
            + "change_after AS changeAfter, extra_info AS extraInfo, failure_reason AS failureReason";

    String FILTER = "WHERE 1 = 1"
            + "<if test='startTime != null'> AND operate_time &gt;= #{startTime}</if>"
            + "<if test='endTime != null'> AND operate_time &lt; #{endTime}</if>"
            + "<if test='operatorAccount != null'> AND operator_account = #{operatorAccount}</if>"
            + "<if test='moduleType != null'> AND module_type = #{moduleType}</if>"
            + "<if test='operationType != null'> AND operation_type = #{operationType}</if>"
            + "<if test='resultStatus != null'> AND result_status = #{resultStatus}</if>"
            + "<if test='cursorTime != null'> AND (operate_time &lt; #{cursorTime} "
            + "OR (operate_time = #{cursorTime} AND id &lt; #{cursorId}))</if>";

    /** 按条件分页查询操作审计记录，按操作时间与主键双列降序。 */
    @Select("<script>SELECT " + COLUMNS + " FROM audit_operation_log " + FILTER
            + " ORDER BY operate_time DESC, id DESC LIMIT #{limit} OFFSET #{offset}</script>")
    List<AuditOperationLogRecord> selectPage(
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            @Param("operatorAccount") String operatorAccount,
            @Param("moduleType") Integer moduleType,
            @Param("operationType") Integer operationType,
            @Param("resultStatus") Integer resultStatus,
            @Param("cursorTime") LocalDateTime cursorTime,
            @Param("cursorId") Long cursorId,
            @Param("limit") int limit,
            @Param("offset") int offset);

    /** 按条件封顶计数，扫描匹配行上限 10001 条。 */
    @Select("<script>SELECT COUNT(*) FROM (SELECT 1 FROM audit_operation_log " + FILTER
            + " LIMIT 10001) t</script>")
    long countCapped(
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            @Param("operatorAccount") String operatorAccount,
            @Param("moduleType") Integer moduleType,
            @Param("operationType") Integer operationType,
            @Param("resultStatus") Integer resultStatus,
            @Param("cursorTime") LocalDateTime cursorTime,
            @Param("cursorId") Long cursorId);

    /** 按日志标识与操作时间定位分区记录。 */
    @Select("SELECT " + COLUMNS + " FROM audit_operation_log "
            + "WHERE id = #{id} AND operate_time = #{operateTime} LIMIT 1")
    AuditOperationLogRecord selectByIdAndOperateTime(
            @Param("id") long id, @Param("operateTime") LocalDateTime operateTime);
}
