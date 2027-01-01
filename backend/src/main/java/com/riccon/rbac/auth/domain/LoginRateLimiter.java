package com.riccon.rbac.auth.domain;

/**
 * 登录请求双维度滑动窗口限流网关接口。
 */
public interface LoginRateLimiter {

    /**
     * 原子判断账号与来源地址窗口额度并记录本次允许请求。
     */
    boolean tryAcquire(
            String accountKey,
            String ipKey,
            int accountLimit,
            int ipLimit,
            int windowSeconds,
            long nowMillis);
}
