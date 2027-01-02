package com.riccon.rbac.audit.domain;

/**
 * 审计模块业务异常：携带错误码、HTTP 状态与契约消息，由接口层异常处理器转换为统一信封。
 */
public class AuditOperationException extends RuntimeException {

    private final int code;
    private final int httpStatus;

    public AuditOperationException(AuditError error) {
        super(error.getMessage());
        this.code = error.getCode();
        this.httpStatus = error.getHttpStatus();
    }

    /** 返回六位业务错误码。 */
    public int getCode() {
        return code;
    }

    /** 返回对应 HTTP 状态码。 */
    public int getHttpStatus() {
        return httpStatus;
    }
}
