package com.riccon.rbac.user.interfaces;

import java.util.List;

/**
 * 用户分页响应。
 */
public record UserPageResponse(long total, List<UserItemResponse> list) {
}
