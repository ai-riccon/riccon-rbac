package com.riccon.rbac.audit.interfaces;

/**
 * 查看完整审计账号请求体，字段与 API-RBAC-007 FullAccountRequest 一致。
 */
public record FullAccountRequest(String logType, String logId, String operateTime) {
}
