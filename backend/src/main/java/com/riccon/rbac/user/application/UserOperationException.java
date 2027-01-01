package com.riccon.rbac.user.application;

import com.riccon.rbac.user.domain.UserError;

/**
 * 用户操作应用层异常：暴露业务错误码、HTTP 状态与契约消息。
 */
public class UserOperationException extends RuntimeException {

    private final int code;
    private final int httpStatus;

    public UserOperationException(UserError error) {
        super(error.getMessage());
        this.code = error.getCode();
        this.httpStatus = error.getHttpStatus();
    }

    public int getCode() {
        return code;
    }

    public int getHttpStatus() {
        return httpStatus;
    }
}
