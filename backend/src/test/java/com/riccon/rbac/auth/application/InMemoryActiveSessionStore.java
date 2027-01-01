package com.riccon.rbac.auth.application;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.riccon.rbac.auth.domain.ActiveSessionStore;
import com.riccon.rbac.auth.domain.SessionCacheValue;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * Redis 活跃会话索引纯内存测试替身，支持故障注入与删除尝试计数。
 */
final class InMemoryActiveSessionStore implements ActiveSessionStore {

    private final Map<String, SessionCacheValue> values = new HashMap<>();
    private final Map<String, Long> ttls = new HashMap<>();
    private final List<String> deleted = new ArrayList<>();
    private boolean failOnSave;
    private boolean failOnFind;
    private boolean failOnDelete;
    private int deleteAttempts;

    void setFailOnSave(boolean failOnSave) {
        this.failOnSave = failOnSave;
    }

    void setFailOnFind(boolean failOnFind) {
        this.failOnFind = failOnFind;
    }

    void setFailOnDelete(boolean failOnDelete) {
        this.failOnDelete = failOnDelete;
    }

    int deleteAttempts() {
        return deleteAttempts;
    }

    Map<String, SessionCacheValue> values() {
        return values;
    }

    Map<String, Long> ttls() {
        return ttls;
    }

    List<String> deleted() {
        return deleted;
    }

    @Override
    public void save(String tokenDigest, SessionCacheValue value, long ttlSeconds) {
        if (failOnSave) {
            throw new BusinessException(ApiErrorCode.COMMON_SERVICE_BUSY);
        }
        values.put(tokenDigest, value);
        ttls.put(tokenDigest, ttlSeconds);
    }

    @Override
    public Optional<SessionCacheValue> find(String tokenDigest) {
        if (failOnFind) {
            throw new BusinessException(ApiErrorCode.COMMON_SERVICE_BUSY);
        }
        return Optional.ofNullable(values.get(tokenDigest));
    }

    @Override
    public Map<String, SessionCacheValue> findAll() {
        if (failOnFind) {
            throw new BusinessException(ApiErrorCode.COMMON_SERVICE_BUSY);
        }
        return new HashMap<>(values);
    }

    @Override
    public void delete(String tokenDigest) {
        deleteAttempts++;
        if (failOnDelete) {
            throw new BusinessException(ApiErrorCode.COMMON_SERVICE_BUSY);
        }
        deleted.add(tokenDigest);
        values.remove(tokenDigest);
        ttls.remove(tokenDigest);
    }
}
