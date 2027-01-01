package com.riccon.rbac.user.interfaces;

import java.util.List;

/**
 * 用户列表/详情响应项。
 */
public record UserItemResponse(
        String userId,
        String loginAccount,
        String realName,
        String deptId,
        String deptName,
        List<UserRoleRefResponse> roles,
        String enableStatus,
        boolean isInitialAdmin,
        int version,
        String createTime,
        String updateTime) {
}
