package com.riccon.rbac.auth.infra;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Repository;

import com.riccon.rbac.auth.domain.SavedSecurityPolicy;
import com.riccon.rbac.auth.domain.SecurityPolicyRepository;

/**
 * 基于 MyBatis 的安全策略仓储实现：读取当前值与集合版本，按 policy_key 以 version 条件更新或插入。
 */
@Repository
public class SecurityPolicyRepositoryImpl implements SecurityPolicyRepository {

    private final AuthSecurityPolicyMapper authSecurityPolicyMapper;

    public SecurityPolicyRepositoryImpl(AuthSecurityPolicyMapper authSecurityPolicyMapper) {
        this.authSecurityPolicyMapper = authSecurityPolicyMapper;
    }

    @Override
    public Map<String, Integer> loadPolicyValues() {
        return loadSavedState().values();
    }

    @Override
    public SavedSecurityPolicy loadSavedState() {
        List<AuthSecurityPolicyRecord> rows = authSecurityPolicyMapper.selectAllRows();
        if (rows == null || rows.isEmpty()) {
            return SavedSecurityPolicy.empty();
        }
        Map<String, Integer> values = new LinkedHashMap<>();
        Integer expectedVersion = null;
        for (AuthSecurityPolicyRecord row : rows) {
            if (row == null || row.getPolicyKey() == null || row.getPolicyValue() == null) {
                continue;
            }
            int rowVersion = row.getVersion() == null ? 0 : row.getVersion();
            if (expectedVersion == null) {
                expectedVersion = rowVersion;
            } else if (!expectedVersion.equals(rowVersion)) {
                throw new IllegalStateException("安全策略集合行版本不一致");
            }
            values.put(row.getPolicyKey(), row.getPolicyValue());
        }
        if (values.isEmpty()) {
            return SavedSecurityPolicy.empty();
        }
        return new SavedSecurityPolicy(values, expectedVersion == null ? 0 : expectedVersion);
    }

    @Override
    public boolean updateValue(String policyKey, int policyValue, int expectedVersion) {
        return authSecurityPolicyMapper.updateValue(policyKey, policyValue, expectedVersion) == 1;
    }

    @Override
    public boolean insertValue(String policyKey, int policyValue, int version) {
        return authSecurityPolicyMapper.insertValue(policyKey, policyValue, version) == 1;
    }
}
