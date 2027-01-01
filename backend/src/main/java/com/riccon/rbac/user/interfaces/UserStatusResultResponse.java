package com.riccon.rbac.user.interfaces;

/**
 * 用户启停响应。
 */
public record UserStatusResultResponse(String userId, String enableStatus, int version) {
}
