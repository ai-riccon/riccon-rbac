package com.riccon.rbac.audit.interfaces;

/**
 * 操作审计导出请求体（API-RBAC-007-03 OperationLogExportRequest），全部字段可选且请求体对象必填。
 */
public record OperationLogExportRequest(
        String startTime,
        String endTime,
        String operatorAccount,
        String moduleType,
        String operationType,
        String resultStatus) {
}
