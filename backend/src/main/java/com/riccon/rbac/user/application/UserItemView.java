package com.riccon.rbac.user.application;

import java.util.List;

/**
 * 用户列表与详情视图（登录账号与姓名已默认脱敏）。
 */
public record UserItemView(
        String userId,
        String loginAccount,
        String realName,
        String deptId,
        String deptName,
        List<UserRoleRefView> roles,
        String enableStatus,
        boolean isInitialAdmin,
        int version,
        String createTime,
        String updateTime) {

    public UserItemView {
        roles = roles == null ? List.of() : List.copyOf(roles);
    }
}
