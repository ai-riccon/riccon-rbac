package com.riccon.rbac.user.application;

/**
 * 用户启停结果视图。
 */
public record UserStatusView(String userId, String enableStatus, int version) {
}
