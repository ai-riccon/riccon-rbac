package com.riccon.rbac.auth.application;

import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riccon.rbac.auth.domain.SavedSecurityPolicy;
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
        return resolveSavedState(securityPolicyRepository.loadSavedState());
    }

    /**
     * 返回当前安全策略 9 项生效值与策略集合乐观锁版本，未保存过时版本为 0。
     */
    @Transactional(readOnly = true)
    public SecurityPolicyView currentPolicyView() {
        SavedSecurityPolicy saved = securityPolicyRepository.loadSavedState();
        SecurityPolicy policy = resolveSavedState(saved);
        int version = saved.isEmpty() ? 0 : saved.version();
        return SecurityPolicyView.from(policy, version);
    }

    /**
     * 将已保存策略项快照解析为生效策略：未保存项使用默认值，未知编码或越界值忽略。
     */
    SecurityPolicy resolveSavedState(SavedSecurityPolicy saved) {
        SecurityPolicy policy = SecurityPolicy.defaults();
        if (saved == null) {
            return policy;
        }
        Map<String, Integer> values = saved.values();
        for (Map.Entry<String, Integer> entry : values.entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null) {
                policy = policy.apply(entry.getKey(), entry.getValue());
            }
        }
        return policy;
    }
}
