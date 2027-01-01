package com.riccon.rbac.auth.infra;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Repository;

import com.riccon.rbac.auth.domain.SecurityPolicyRepository;

/**
 * 基于 MyBatis 的安全策略只读仓储实现。
 */
@Repository
public class SecurityPolicyRepositoryImpl implements SecurityPolicyRepository {

    private final AuthSecurityPolicyMapper authSecurityPolicyMapper;

    public SecurityPolicyRepositoryImpl(AuthSecurityPolicyMapper authSecurityPolicyMapper) {
        this.authSecurityPolicyMapper = authSecurityPolicyMapper;
    }

    @Override
    public Map<String, Integer> loadPolicyValues() {
        Map<String, Integer> values = new HashMap<>();
        List<Map<String, Object>> rows = authSecurityPolicyMapper.selectAll();
        if (rows == null) {
            return values;
        }
        for (Map<String, Object> row : rows) {
            Object key = read(row, "policyKey");
            Object value = read(row, "policyValue");
            if (key instanceof String policyKey && value instanceof Number number) {
                values.put(policyKey, number.intValue());
            }
        }
        return values;
    }

    private Object read(Map<String, Object> row, String expectedKey) {
        for (Map.Entry<String, Object> entry : row.entrySet()) {
            if (normalize(entry.getKey()).equals(normalize(expectedKey))) {
                return entry.getValue();
            }
        }
        return null;
    }

    private String normalize(String key) {
        return key == null ? "" : key.replace("_", "").toLowerCase();
    }
}
