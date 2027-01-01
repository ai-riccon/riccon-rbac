package com.riccon.rbac.user.interfaces;

/**
 * 重置用户密码请求体（API-RBAC-002-06）。
 */
public record ResetUserPasswordRequest(String newPassword, Integer version) {
}
