package com.riccon.rbac.config.param.interfaces;

/**
 * 参数启用/停用请求体（API-RBAC-006-15）。
 */
public record UpdateParamStatusRequest(String enableStatus, Integer version) {
}
