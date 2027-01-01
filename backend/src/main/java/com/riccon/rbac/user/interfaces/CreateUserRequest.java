package com.riccon.rbac.user.interfaces;

import java.util.List;

/**
 * 新增用户请求体（API-RBAC-002-03）。
 */
public record CreateUserRequest(
        String loginAccount,
        String realName,
        String deptId,
        List<String> roleIds,
        String initialPassword) {
}
