package com.riccon.rbac.audit.infra;

import java.time.LocalDateTime;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * audit_login_log 只读查询 Mapper：全部 SQL 参数化、显式列名，仅访问本模块独占表。
 */
@Mapper
public interface AuditLoginLogMapper {

    String COLUMNS = "id, operate_time AS operateTime, login_account AS loginAccount, "
            + "event_type AS eventType, source_ip AS sourceIp, result_status AS resultStatus, "
            + "failure_reason AS failureReason, operator_id AS operatorId, operator_account AS operatorAccount";

    String FILTER = "WHERE 1 = 1"
            + "<if test='startTime != null'> AND operate_time &gt;= #{startTime}</if>"
            + "<if test='endTime != null'> AND operate_time &lt; #{endTime}</if>"
            + "<if test='loginAccount != null'> AND login_account = #{loginAccount}</if>"
            + "<if test='sourceIp != null'> AND source_ip = #{sourceIp}</if>"
            + "<if test='resultStatus != null'> AND result_status = #{resultStatus}</if>"
            + "<if test='eventType != null'> AND event_type = #{eventType}</if>"
            + "<if test='cursorTime != null'> AND (operate_time &lt; #{cursorTime} "
            + "OR (operate_time = #{cursorTime} AND id &lt; #{cursorId}))</if>";

    /** 按条件分页查询登录日志，按操作时间与主键双列降序。 */
    @Select("<script>SELECT " + COLUMNS + " FROM audit_login_log " + FILTER
            + " ORDER BY operate_time DESC, id DESC LIMIT #{limit} OFFSET #{offset}</script>")
    List<AuditLoginLogRecord> selectPage(
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            @Param("loginAccount") String loginAccount,
            @Param("sourceIp") String sourceIp,
            @Param("resultStatus") Integer resultStatus,
            @Param("eventType") Integer eventType,
            @Param("cursorTime") LocalDateTime cursorTime,
            @Param("cursorId") Long cursorId,
            @Param("limit") int limit,
            @Param("offset") int offset);

    /** 按条件封顶计数，扫描匹配行上限 10001 条。 */
    @Select("<script>SELECT COUNT(*) FROM (SELECT 1 FROM audit_login_log " + FILTER
            + " LIMIT 10001) t</script>")
    long countCapped(
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            @Param("loginAccount") String loginAccount,
            @Param("sourceIp") String sourceIp,
            @Param("resultStatus") Integer resultStatus,
            @Param("eventType") Integer eventType,
            @Param("cursorTime") LocalDateTime cursorTime,
            @Param("cursorId") Long cursorId);

    /** 按日志标识与操作时间定位分区记录。 */
    @Select("SELECT " + COLUMNS + " FROM audit_login_log "
            + "WHERE id = #{id} AND operate_time = #{operateTime} LIMIT 1")
    AuditLoginLogRecord selectByIdAndOperateTime(
            @Param("id") long id, @Param("operateTime") LocalDateTime operateTime);
}
