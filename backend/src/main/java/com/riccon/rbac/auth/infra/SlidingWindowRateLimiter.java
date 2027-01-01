package com.riccon.rbac.auth.infra;

import java.util.List;
import java.util.UUID;

import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import com.riccon.rbac.auth.domain.RateLimiter;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * Redis ZSET 单维度滑动窗口限流器，首次写入即设置过期时间，计数与判断由 Lua 原子完成。
 */
@Component
public class SlidingWindowRateLimiter implements RateLimiter {

    private static final String SCRIPT_TEXT = """
            local key = KEYS[1]
            local now = tonumber(ARGV[1])
            local windowMillis = tonumber(ARGV[2])
            local limit = tonumber(ARGV[3])
            local member = ARGV[4]
            redis.call('ZREMRANGEBYSCORE', key, '-inf', now - windowMillis)
            local count = redis.call('ZCARD', key)
            if count >= limit then
              return 0
            end
            redis.call('ZADD', key, now, member)
            redis.call('PEXPIRE', key, windowMillis + 5000)
            return 1
            """;
    private static final DefaultRedisScript<Long> SCRIPT = new DefaultRedisScript<>(SCRIPT_TEXT, Long.class);

    private final StringRedisTemplate redisTemplate;

    public SlidingWindowRateLimiter(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * 尝试在窗口内获取一次额度，成功返回 true，达到上限返回 false，Redis 异常抛出 100007。
     */
    public boolean tryAcquire(String key, int limit, int windowSeconds, long nowMillis) {
        long windowMillis = windowSeconds * 1000L;
        Long result;
        try {
            result = redisTemplate.execute(
                    SCRIPT,
                    List.of(key),
                    String.valueOf(nowMillis),
                    String.valueOf(windowMillis),
                    String.valueOf(limit),
                    UUID.randomUUID().toString());
        } catch (DataAccessException exception) {
            throw new BusinessException(
                    ApiErrorCode.COMMON_SERVICE_BUSY, ApiErrorCode.COMMON_SERVICE_BUSY.getMessage(), exception);
        }
        if (result == null) {
            throw new BusinessException(ApiErrorCode.COMMON_SERVICE_BUSY);
        }
        return result == 1L;
    }
}
