package com.riccon.rbac.auth.domain;

/**
 * 活跃会话索引值，仅保存会话索引字段，不保存令牌明文。
 */
public record SessionCacheValue(
        long userId,
        long loginTimeMillis,
        long lastActiveTimeMillis,
        String sourceIp,
        long absoluteExpireMillis) {
}
