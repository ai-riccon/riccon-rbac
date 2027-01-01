package com.riccon.rbac.auth.application;

import java.util.List;

/**
 * 在线会话分页视图（API-RBAC-001-04 OnlineSessionPage）。
 */
public record OnlineSessionPageView(int total, List<OnlineSessionItemView> list) {
}
