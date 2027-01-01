package com.riccon.rbac.auth.interfaces;

/**
 * 按用户强制下线响应载荷（API-RBAC-001-05 ForceLogoutResult）。
 */
public record ForceLogoutResult(String userId, int invalidatedSessionCount) {
}
