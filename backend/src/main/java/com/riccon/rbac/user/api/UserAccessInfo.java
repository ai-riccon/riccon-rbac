package com.riccon.rbac.user.api;

import java.util.Set;

/**
 * 用户存在性、启用状态与角色集合的最小只读视图（IF-USER-12）。
 *
 * @param userId 用户标识
 * @param loginAccount 登录账号
 * @param realName 姓名
 * @param deptId 归属部门标识
 * @param enableStatus 账号状态：1 启用，2 停用
 * @param roleIds 未删除的用户角色标识集合
 */
public record UserAccessInfo(
        long userId,
        String loginAccount,
        String realName,
        long deptId,
        int enableStatus,
        Set<Long> roleIds) {

    public boolean isEnabled() {
        return enableStatus == UserLoginInfo.STATUS_ENABLED;
    }
}
