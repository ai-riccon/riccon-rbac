package com.riccon.rbac.user.interfaces;

import java.util.List;

/**
 * 编辑用户请求体（API-RBAC-002-04）。
 */
public record UpdateUserRequest(
        String loginAccount,
        String realName,
        String deptId,
        List<String> roleIds,
        String enableStatus,
        Integer version) {
}
