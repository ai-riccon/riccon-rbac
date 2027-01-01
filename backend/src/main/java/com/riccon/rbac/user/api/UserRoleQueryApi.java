package com.riccon.rbac.user.api;

import java.util.Collection;
import java.util.Map;

/**
 * MOD-USER 向 MOD-ROLE 公开的角色关联用户统计与校验接口（IF-USER-10）。
 */
public interface UserRoleQueryApi {

    /**
     * 按角色统计未删除关联用户数。
     *
     * @param roleId 角色标识
     * @return 未删除 user_role 关联用户数
     */
    long countActiveUsersByRoleId(long roleId);

    /**
     * 判断角色是否存在未删除关联用户。
     *
     * @param roleId 角色标识
     * @return 存在关联用户返回 true
     */
    boolean existsActiveUserByRoleId(long roleId);

    /**
     * 按角色标识批量统计未删除关联用户数。
     *
     * @param roleIds 角色标识集合
     * @return 角色标识到关联用户数的映射，无关联角色不包含或值为 0
     */
    Map<Long, Long> countActiveUsersByRoleIds(Collection<Long> roleIds);
}
