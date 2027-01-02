package com.riccon.rbac.audit.application.export;

/**
 * 登录日志导出请求原始筛选条件，null 表示请求体缺失。
 */
public record LoginLogExportCriteria(
        String startTime,
        String endTime,
        String loginAccount,
        String sourceIp,
        String resultStatus,
        String eventType) {
}
