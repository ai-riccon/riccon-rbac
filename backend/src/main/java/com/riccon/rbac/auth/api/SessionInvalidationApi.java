package com.riccon.rbac.auth.api;

/**
 * IF-AUTH-11 用户会话失效公开应用接口：数据库部分在调用方事务内执行，提交后清理 Redis 活跃索引。
 */
public interface SessionInvalidationApi {

    /**
     * 在调用方 MySQL 事务内将指定用户全部 ACTIVE 会话迁移为 INVALIDATED，排除指定当前会话摘要；
     * 提交后复用会话清理编排执行 Redis 活跃索引清理重试、告警与待补偿。
     *
     * @param userId 用户标识
     * @param excludeTokenDigest 需排除的当前会话令牌摘要，可为空
     * @return 失效会话数量
     */
    SessionInvalidationResult invalidateUserSessions(long userId, String excludeTokenDigest);
}
