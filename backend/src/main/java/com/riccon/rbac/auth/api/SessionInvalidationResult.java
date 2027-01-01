package com.riccon.rbac.auth.api;

/**
 * IF-AUTH-11 会话失效结果值对象。
 */
public record SessionInvalidationResult(int invalidatedCount) {
}
