package com.riccon.rbac.audit.interfaces;

/**
 * 登录日志导出请求体（API-RBAC-007-04 LoginLogExportRequest），全部字段可选且请求体对象必填。
 */
public record LoginLogExportRequest(
        String startTime,
        String endTime,
        String loginAccount,
        String sourceIp,
        String resultStatus,
        String eventType) {
}
