package com.riccon.rbac.user.infra;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Repository;

import com.riccon.rbac.user.domain.UserRoleRepository;

/**
 * 用户角色关联仓储实现：批量 IN 分片、去重后逻辑替换。
 */
@Repository
public class UserRoleRepositoryImpl implements UserRoleRepository {

    private static final int BATCH_SIZE = 500;

    private final UserRoleAdminMapper mapper;

    public UserRoleRepositoryImpl(UserRoleAdminMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public List<Long> findRoleIdsByUserId(long userId) {
        List<Long> ids = mapper.selectRoleIdsByUserId(userId);
        return ids == null ? List.of() : ids;
    }

    @Override
    public Map<Long, List<Long>> findRoleIdsByUserIds(Collection<Long> userIds) {
        Map<Long, List<Long>> result = new LinkedHashMap<>();
        if (userIds == null || userIds.isEmpty()) {
            return result;
        }
        List<Long> distinct = new ArrayList<>(new LinkedHashSet<>(userIds));
        for (int start = 0; start < distinct.size(); start += BATCH_SIZE) {
            List<Long> batch = distinct.subList(start, Math.min(start + BATCH_SIZE, distinct.size()));
            List<Map<String, Object>> rows = mapper.selectRoleLinksByUserIds(batch);
            if (rows == null) {
                continue;
            }
            for (Map<String, Object> row : rows) {
                long userId = asLong(read(row, "userId"));
                long roleId = asLong(read(row, "roleId"));
                if (userId > 0L && roleId > 0L) {
                    result.computeIfAbsent(userId, key -> new ArrayList<>()).add(roleId);
                }
            }
        }
        return result;
    }

    @Override
    public void replaceRoles(long userId, Collection<Long> roleIds, LocalDateTime updateTime) {
        mapper.logicalDeleteByUserId(userId, updateTime);
        if (roleIds == null || roleIds.isEmpty()) {
            return;
        }
        List<Long> distinct = new ArrayList<>(new LinkedHashSet<>(roleIds));
        for (int start = 0; start < distinct.size(); start += BATCH_SIZE) {
            mapper.insertRoles(
                    userId,
                    distinct.subList(start, Math.min(start + BATCH_SIZE, distinct.size())),
                    updateTime);
        }
    }

    @Override
    public void clearByUserDelete(long userId, LocalDateTime updateTime) {
        mapper.clearByUserDelete(userId, updateTime);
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
