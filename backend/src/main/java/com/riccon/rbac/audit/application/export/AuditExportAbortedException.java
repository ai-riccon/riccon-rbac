package com.riccon.rbac.audit.application.export;

/**
 * 审计导出流中止异常：携带超时、客户端中断或流异常的原因，供应用服务追加失败导出审计。
 */
public class AuditExportAbortedException extends RuntimeException {

    public AuditExportAbortedException(String reason) {
        super(reason);
    }

    public AuditExportAbortedException(String reason, Throwable cause) {
        super(reason, cause);
    }
}
