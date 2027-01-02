package com.riccon.rbac.audit.domain;

/**
 * 审计模块业务错误码：覆盖参数校验与时间范围/分页游标错误，与 API-RBAC-007 登记一致。
 */
public enum AuditError {

    INVALID_PARAM(100001, 400, "请求参数不合法"),
    TIME_RANGE_INVALID(170001, 400, "时间范围不合法"),
    PAGINATION_INVALID(170002, 400, "分页参数不合法"),
    EXPORT_FAILED(170003, 500, "导出失败"),
    EXPORT_CONCURRENCY_EXCEEDED(170004, 429, "导出并发超限，请稍后重试");

    private final int code;
    private final int httpStatus;
    private final String message;

    AuditError(int code, int httpStatus, String message) {
        this.code = code;
        this.httpStatus = httpStatus;
        this.message = message;
    }

    /** 返回六位业务错误码。 */
    public int getCode() {
        return code;
    }

    /** 返回对应 HTTP 状态码。 */
    public int getHttpStatus() {
        return httpStatus;
    }

    /** 返回契约错误消息。 */
    public String getMessage() {
        return message;
    }
}
