package com.riccon.rbac.audit.domain;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 操作审计日志只读仓储接口：仅查询自有审计表，不提供修改或删除能力。
 */
public interface AuditOperationLogRepository {

    /** 按过滤条件分页查询操作审计记录，按 operate_time 降序、id 降序返回。 */
    List<AuditOperationLog> findPage(AuditOperationLogFilter filter);

    /** 按筛选条件与复合游标批量读取导出记录，设置单批查询超时秒数，按 operate_time 降序、id 降序返回。 */
    List<AuditOperationLog> findExportBatch(AuditOperationLogFilter filter, int queryTimeoutSeconds);

    /** 按过滤条件统计匹配记录数，扫描上限 10001 条用于封顶计数。 */
    long countCapped(AuditOperationLogFilter filter);

    /** 按日志标识与操作时间定位分区记录。 */
    Optional<AuditOperationLog> findByIdAndOperateTime(long id, LocalDateTime operateTime);
}
