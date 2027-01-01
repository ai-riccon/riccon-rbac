package com.riccon.rbac.auth.interfaces;

import java.util.List;

/**
 * 在线会话分页响应载荷（API-RBAC-001-04 OnlineSessionPage）。
 */
public record OnlineSessionPage(int total, List<OnlineSessionItem> list) {
}
