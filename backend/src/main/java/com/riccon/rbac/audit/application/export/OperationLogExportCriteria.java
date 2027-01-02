package com.riccon.rbac.audit.application.export;

/**
 * 操作审计导出请求原始筛选条件，null 表示请求体缺失。
 */
public record OperationLogExportCriteria(
        String startTime,
        String endTime,
        String operatorAccount,
        String moduleType,
        String operationType,
        String resultStatus) {
}
