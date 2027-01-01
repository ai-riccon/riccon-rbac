package com.riccon.rbac.auth.infra;

import java.util.List;
import java.util.UUID;

import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import com.riccon.rbac.auth.domain.LoginRateLimiter;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * 登录请求双维度（账号与来源地址）滑动窗口 Redis 存储，双键判断与计入由一个 Lua 原子完成。
 */
@Component
public class LoginRateLimitRedisStore implements LoginRateLimiter {

    private static final String SCRIPT_TEXT = """
            local now = tonumber(ARGV[1])
            local windowMillis = tonumber(ARGV[2])
            local accountLimit = tonumber(ARGV[3])
            local ipLimit = tonumber(ARGV[4])
            local member = ARGV[5]
            redis.call('ZREMRANGEBYSCORE', KEYS[1], '-inf', now - windowMillis)
            redis.call('ZREMRANGEBYSCORE', KEYS[2], '-inf', now - windowMillis)
            if redis.call('ZCARD', KEYS[1]) >= accountLimit then
              return 0
            end
            if redis.call('ZCARD', KEYS[2]) >= ipLimit then
              return 0
            end
            redis.call('ZADD', KEYS[1], now, member)
            redis.call('ZADD', KEYS[2], now, member)
            redis.call('PEXPIRE', KEYS[1], windowMillis + 5000)
            redis.call('PEXPIRE', KEYS[2], windowMillis + 5000)
            return 1
            """;
    private static final DefaultRedisScript<Long> SCRIPT = new DefaultRedisScript<>(SCRIPT_TEXT, Long.class);

    private final StringRedisTemplate redisTemplate;

    public LoginRateLimitRedisStore(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * 原子判断账号与来源地址窗口额度并记录本次允许请求，Redis 异常抛出 100007。
     */
    public boolean tryAcquire(
            String accountKey,
            String ipKey,
            int accountLimit,
            int ipLimit,
            int windowSeconds,
            long nowMillis) {
        long windowMillis = windowSeconds * 1000L;
        Long result;
        try {
            result = redisTemplate.execute(
                    SCRIPT,
                    List.of(accountKey, ipKey),
                    String.valueOf(nowMillis),
                    String.valueOf(windowMillis),
                    String.valueOf(accountLimit),
                    String.valueOf(ipLimit),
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
