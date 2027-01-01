package com.riccon.rbac.auth.application;

/**
 * 安全策略保存业务异常：非法参数按 API-RBAC-001-07 返回 110013 与 HTTP 400。
 */
public class SecurityPolicyOperationException extends RuntimeException {

    public static final int CODE = 110013;
    public static final int HTTP_STATUS = 400;

    public SecurityPolicyOperationException(String message) {
        this(message, null);
    }

    public SecurityPolicyOperationException(String message, Throwable cause) {
        super(message == null || message.isBlank() ? "安全策略参数不合法" : message, cause);
    }

    public int getCode() {
        return CODE;
    }

    public int getHttpStatus() {
        return HTTP_STATUS;
    }
}
