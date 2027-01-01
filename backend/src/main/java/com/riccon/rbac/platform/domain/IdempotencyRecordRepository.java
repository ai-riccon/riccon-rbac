package com.riccon.rbac.platform.domain;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * 幂等记录仓储接口，由平台基础设施层实现。
 */
public interface IdempotencyRecordRepository {

    /**
     * 按接口标识与幂等键查询幂等记录。
     */
    Optional<IdempotencyRecord> find(String interfaceCode, String idempotencyKey);

    /**
     * 写入首次请求指纹与响应快照记录。
     */
    void insert(IdempotencyRecord record);

    /**
     * 物理删除指定接口与幂等键下已过期的记录，返回删除行数。
     */
    int deleteExpiredByKey(String interfaceCode, String idempotencyKey, LocalDateTime now);

    /**
     * 分批物理清理已过期记录。
     */
    int deleteExpiredBefore(LocalDateTime now);
}
