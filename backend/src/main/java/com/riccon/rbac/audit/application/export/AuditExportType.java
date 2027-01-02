package com.riccon.rbac.audit.application.export;

/**
 * 审计导出类型：区分操作审计导出与登录日志导出，映射下载文件名与审计对象名称。
 */
public enum AuditExportType {

    OPERATION_LOG("operation-logs.csv"),
    LOGIN_LOG("login-logs.csv");

    private final String fileName;

    AuditExportType(String fileName) {
        this.fileName = fileName;
    }

    /** 返回附件下载文件名。 */
    public String fileName() {
        return fileName;
    }
}
