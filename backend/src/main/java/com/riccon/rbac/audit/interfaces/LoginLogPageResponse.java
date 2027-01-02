package com.riccon.rbac.audit.interfaces;

import java.util.List;

/**
 * 登录日志分页或游标响应体，字段与 API-RBAC-007 LoginLogPage 一致。
 */
public record LoginLogPageResponse(
        int total, boolean totalCapped, List<LoginLogItemResponse> list, String nextCursor) {
}
