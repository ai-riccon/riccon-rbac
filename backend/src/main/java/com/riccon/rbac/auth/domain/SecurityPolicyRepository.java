package com.riccon.rbac.auth.domain;

import java.util.Map;

/**
 * 安全策略当前值只读仓储接口。
 */
public interface SecurityPolicyRepository {

    /**
     * 读取已保存的策略项编码与整数值映射。
     */
    Map<String, Integer> loadPolicyValues();
}
