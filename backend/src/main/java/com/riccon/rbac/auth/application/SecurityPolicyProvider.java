package com.riccon.rbac.auth.application;

import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riccon.rbac.auth.domain.SecurityPolicy;
import com.riccon.rbac.auth.domain.SecurityPolicyRepository;

/**
 * 安全策略读取服务：未保存策略项回退系统默认值，非法值忽略，读取直接查询数据库不缓存。
 */
@Service
public class SecurityPolicyProvider {

    private final SecurityPolicyRepository securityPolicyRepository;

    public SecurityPolicyProvider(SecurityPolicyRepository securityPolicyRepository) {
        this.securityPolicyRepository = securityPolicyRepository;
    }

    /**
     * 返回当前安全策略生效值。
     */
    @Transactional(readOnly = true)
    public SecurityPolicy currentPolicy() {
        SecurityPolicy policy = SecurityPolicy.defaults();
        Map<String, Integer> values = securityPolicyRepository.loadPolicyValues();
        for (Map.Entry<String, Integer> entry : values.entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null) {
                policy = policy.apply(entry.getKey(), entry.getValue());
            }
        }
        return policy;
    }
}
