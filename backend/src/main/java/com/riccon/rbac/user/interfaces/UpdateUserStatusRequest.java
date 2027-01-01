package com.riccon.rbac.user.interfaces;

/**
 * 用户启停请求体（API-RBAC-002-05）。
 */
public record UpdateUserStatusRequest(String enableStatus, Integer version) {
}
