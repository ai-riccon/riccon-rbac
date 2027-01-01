package com.riccon.rbac.auth.domain;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 会话持久记录仓储接口，由基础设施层基于 auth_session 表实现。
 */
public interface SessionRepository {

    /**
     * 新增有效会话记录。
     */
    void insert(
            long userId,
            String tokenDigest,
            LocalDateTime loginTime,
            LocalDateTime lastActiveTime,
            String sourceIp,
            LocalDateTime absoluteExpireTime,
            int sessionStatus);

    /**
     * 按令牌摘要查询会话记录。
     */
    Optional<AuthSession> findByTokenDigest(String tokenDigest);

    /**
     * 按乐观锁条件更新最后活动时间。
     */
    void updateLastActive(long id, int version, LocalDateTime lastActiveTime);

    /**
     * 按乐观锁条件将会话标记为到期失效。
     */
    void markExpired(long id, int version, LocalDateTime invalidTime);

    /**
     * 事务内查询并锁定指定用户的全部 ACTIVE 会话记录。
     */
    List<AuthSession> findActiveByUserIdForUpdate(long userId);

    /**
     * 按乐观锁条件将会话从 ACTIVE 迁移到目标状态并记录失效时间，返回更新行数。
     */
    int updateStatus(long id, int version, int sessionStatus, LocalDateTime invalidTime);

    /**
     * 标记单条会话的 Redis 活跃索引待补偿。
     */
    void markRedisCleanupPending(long id);

    /**
     * 批量标记多条会话的 Redis 活跃索引待补偿。
     */
    void markRedisCleanupPendingBatch(List<Long> sessionIds);

    /**
     * 查询未失效且在绝对有效期内、用于重建 Redis 活跃索引的会话候选记录。
     */
    List<AuthSession> findActiveForRebuild(LocalDateTime now, int limit);
}
