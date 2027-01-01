package com.riccon.rbac.auth.application;

/**
 * 按用户强制下线结果视图（API-RBAC-001-05 ForceLogoutResult）。
 */
public record ForceOfflineView(String userId, int invalidatedSessionCount) {
}
