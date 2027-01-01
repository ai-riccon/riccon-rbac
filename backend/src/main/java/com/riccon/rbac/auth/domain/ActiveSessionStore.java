package com.riccon.rbac.auth.domain;

import java.util.Map;
import java.util.Optional;

/**
 * Redis 活跃会话索引网关接口，由基础设施层实现。
 */
public interface ActiveSessionStore {

    /**
     * 写入或刷新活跃会话索引并设置剩余 TTL。
     */
    void save(String tokenDigest, SessionCacheValue value, long ttlSeconds);

    /**
     * 读取活跃会话索引，未命中返回空。
     */
    Optional<SessionCacheValue> find(String tokenDigest);

    /**
     * 分批扫描全部活跃会话索引，键为令牌摘要，值为会话索引字段。
     */
    Map<String, SessionCacheValue> findAll();

    /**
     * 删除活跃会话索引。
     */
    void delete(String tokenDigest);
}
