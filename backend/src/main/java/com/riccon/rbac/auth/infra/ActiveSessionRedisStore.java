package com.riccon.rbac.auth.infra;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import com.riccon.rbac.auth.domain.ActiveSessionStore;
import com.riccon.rbac.auth.domain.SessionCacheValue;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;

import tools.jackson.databind.ObjectMapper;

/**
 * Redis 活跃会话索引存储，键为令牌 SHA-256 摘要，值仅包含会话索引字段并始终带 TTL。
 */
@Component
public class ActiveSessionRedisStore implements ActiveSessionStore {

    private static final String KEY_PREFIX = "rbac:auth:session:";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public ActiveSessionRedisStore(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public void save(String tokenDigest, SessionCacheValue value, long ttlSeconds) {
        if (ttlSeconds <= 0) {
            return;
        }
        String json = objectMapper.writeValueAsString(value);
        try {
            redisTemplate.opsForValue().set(KEY_PREFIX + tokenDigest, json, Duration.ofSeconds(ttlSeconds));
        } catch (DataAccessException exception) {
            throw new BusinessException(
                    ApiErrorCode.COMMON_SERVICE_BUSY, ApiErrorCode.COMMON_SERVICE_BUSY.getMessage(), exception);
        }
    }

    @Override
    public Optional<SessionCacheValue> find(String tokenDigest) {
        String raw;
        try {
            raw = redisTemplate.opsForValue().get(KEY_PREFIX + tokenDigest);
        } catch (DataAccessException exception) {
            throw new BusinessException(
                    ApiErrorCode.COMMON_SERVICE_BUSY, ApiErrorCode.COMMON_SERVICE_BUSY.getMessage(), exception);
        }
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(objectMapper.readValue(raw, SessionCacheValue.class));
        } catch (RuntimeException exception) {
            return Optional.empty();
        }
    }

    @Override
    public Map<String, SessionCacheValue> findAll() {
        Map<String, SessionCacheValue> result = new LinkedHashMap<>();
        ScanOptions options = ScanOptions.scanOptions().match(KEY_PREFIX + "*").count(500).build();
        try (Cursor<String> cursor = redisTemplate.scan(options)) {
            while (cursor.hasNext()) {
                String key = cursor.next();
                String raw = redisTemplate.opsForValue().get(key);
                if (raw == null || raw.isBlank()) {
                    continue;
                }
                try {
                    SessionCacheValue value = objectMapper.readValue(raw, SessionCacheValue.class);
                    if (key.startsWith(KEY_PREFIX)) {
                        result.put(key.substring(KEY_PREFIX.length()), value);
                    }
                } catch (RuntimeException ignored) {
                    // 损坏的索引值忽略，避免影响在线会话列表查询与后续清理。
                }
            }
        } catch (DataAccessException exception) {
            throw new BusinessException(
                    ApiErrorCode.COMMON_SERVICE_BUSY, ApiErrorCode.COMMON_SERVICE_BUSY.getMessage(), exception);
        }
        return result;
    }

    @Override
    public void delete(String tokenDigest) {
        try {
            redisTemplate.delete(KEY_PREFIX + tokenDigest);
        } catch (DataAccessException exception) {
            throw new BusinessException(
                    ApiErrorCode.COMMON_SERVICE_BUSY, ApiErrorCode.COMMON_SERVICE_BUSY.getMessage(), exception);
        }
    }
}
