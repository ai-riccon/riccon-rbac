package com.riccon.rbac.role.interfaces;

/**
 * 数据范围判定响应体（API-RBAC-003-11）。
 */
public record DataScopeCheckResponse(boolean allowed) {
}
