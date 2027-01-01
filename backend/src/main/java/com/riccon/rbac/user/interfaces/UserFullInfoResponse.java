package com.riccon.rbac.user.interfaces;

/**
 * 用户完整信息响应。
 */
public record UserFullInfoResponse(String userId, String loginAccount, String realName) {
}
