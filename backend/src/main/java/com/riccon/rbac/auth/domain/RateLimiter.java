package com.riccon.rbac.auth.domain;

/**
 * 单维度滑动窗口限流网关接口。
 */
public interface RateLimiter {

    /**
     * 尝试在窗口内获取一次额度，成功返回 true，达到上限返回 false。
     */
    boolean tryAcquire(String key, int limit, int windowSeconds, long nowMillis);
}
