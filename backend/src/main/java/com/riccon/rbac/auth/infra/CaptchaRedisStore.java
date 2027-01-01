package com.riccon.rbac.auth.infra;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import com.riccon.rbac.auth.domain.CaptchaChallenge;
import com.riccon.rbac.auth.domain.CaptchaStore;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;

import tools.jackson.databind.ObjectMapper;

/**
 * 图形验证码 Redis 存储：键值带 TTL，校验时通过 Lua 原子读取并删除保证一次性使用。
 */
@Component
public class CaptchaRedisStore implements CaptchaStore {

    private static final String KEY_PREFIX = "rbac:auth:captcha:";
    private static final String GET_DELETE_SCRIPT_TEXT = """
            local value = redis.call('GET', KEYS[1])
            if value then
              redis.call('DEL', KEYS[1])
            end
            return value
            """;
    private static final DefaultRedisScript<String> GET_DELETE_SCRIPT =
            new DefaultRedisScript<>(GET_DELETE_SCRIPT_TEXT, String.class);

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public CaptchaRedisStore(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public void save(String captchaId, CaptchaChallenge challenge, int ttlSeconds) {
        String value = objectMapper.writeValueAsString(challenge);
        try {
            redisTemplate.opsForValue().set(KEY_PREFIX + captchaId, value, Duration.ofSeconds(ttlSeconds));
        } catch (DataAccessException exception) {
            throw new BusinessException(
                    ApiErrorCode.COMMON_SERVICE_BUSY, ApiErrorCode.COMMON_SERVICE_BUSY.getMessage(), exception);
        }
    }

    @Override
    public Optional<CaptchaChallenge> consume(String captchaId) {
        String raw;
        try {
            raw = redisTemplate.execute(GET_DELETE_SCRIPT, List.of(KEY_PREFIX + captchaId));
        } catch (DataAccessException exception) {
            throw new BusinessException(
                    ApiErrorCode.COMMON_SERVICE_BUSY, ApiErrorCode.COMMON_SERVICE_BUSY.getMessage(), exception);
        }
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(objectMapper.readValue(raw, CaptchaChallenge.class));
        } catch (RuntimeException exception) {
            return Optional.empty();
        }
    }
}
