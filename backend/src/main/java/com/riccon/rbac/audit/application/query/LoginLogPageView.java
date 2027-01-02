package com.riccon.rbac.audit.application.query;

import java.util.List;

/**
 * 登录日志分页或游标响应视图：total 封顶 10001，nextCursor 仅无更多记录时为 null。
 */
public record LoginLogPageView(
        int total, boolean totalCapped, List<LoginLogItemView> list, String nextCursor) {
}
