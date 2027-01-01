package com.riccon.rbac.user.application;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riccon.rbac.user.api.UserRoleQueryApi;
import com.riccon.rbac.user.infra.UserRoleQueryMapper;

/**
 * IF-USER-10 角色关联用户统计最小只读实现：批量按每批不超过 1000 个角色查询 user_role。
 */
@Service
public class UserRoleQueryService implements UserRoleQueryApi {

    private static final int BATCH_SIZE = 1000;

    private final UserRoleQueryMapper userRoleQueryMapper;

    public UserRoleQueryService(UserRoleQueryMapper userRoleQueryMapper) {
        this.userRoleQueryMapper = userRoleQueryMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public long countActiveUsersByRoleId(long roleId) {
        if (roleId <= 0L) {
            return 0L;
        }
        return userRoleQueryMapper.countActiveUsersByRoleId(roleId);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsActiveUserByRoleId(long roleId) {
        return countActiveUsersByRoleId(roleId) > 0L;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, Long> countActiveUsersByRoleIds(Collection<Long> roleIds) {
        Map<Long, Long> result = new LinkedHashMap<>();
        if (roleIds == null || roleIds.isEmpty()) {
            return result;
        }
        List<Long> distinct = new ArrayList<>(new LinkedHashSet<>(roleIds));
        for (int start = 0; start < distinct.size(); start += BATCH_SIZE) {
            List<Long> batch = distinct.subList(start, Math.min(start + BATCH_SIZE, distinct.size()));
            List<Map<String, Object>> rows = userRoleQueryMapper.countActiveUsersByRoleIds(batch);
            if (rows == null) {
                continue;
            }
            for (Map<String, Object> row : rows) {
                long roleId = asLong(read(row, "roleId"));
                long userCount = asLong(read(row, "userCount"));
                if (roleId > 0L) {
                    result.put(roleId, userCount);
                }
            }
        }
        return result;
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

    private long asLong(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }
}
