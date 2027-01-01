package com.riccon.rbac.user.interfaces;

/**
 * 用户新增/编辑/重置密码响应。
 */
public record UserIdVersionResponse(String userId, int version) {
}
