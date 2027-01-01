package com.riccon.rbac.auth.domain;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 已持久化安全策略快照：策略项编码到值与策略集合乐观锁版本，无记录时为空映射且版本为 0。
 */
public record SavedSecurityPolicy(Map<String, Integer> values, int version) {

    public SavedSecurityPolicy {
        values = values == null
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }

    public static SavedSecurityPolicy empty() {
        return new SavedSecurityPolicy(Map.of(), 0);
    }

    public boolean isEmpty() {
        return values.isEmpty();
    }
}
