package com.riccon.rbac.user.domain;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 用户角色关联仓储接口：仅访问 user_role 表，负责逻辑替换与删除清理。
 */
public interface UserRoleRepository {

    List<Long> findRoleIdsByUserId(long userId);

    Map<Long, List<Long>> findRoleIdsByUserIds(Collection<Long> userIds);

    void replaceRoles(long userId, Collection<Long> roleIds, LocalDateTime updateTime);

    void clearByUserDelete(long userId, LocalDateTime updateTime);
}
