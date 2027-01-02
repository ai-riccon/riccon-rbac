package com.riccon.rbac.config.param.application;

import com.riccon.rbac.config.param.domain.ParamError;

/**
 * 参数接口业务异常：携带 ParamError 的错误码、HTTP 状态与用户可读提示。
 */
public class ParamOperationException extends RuntimeException {

    private final ParamError error;

    public ParamOperationException(ParamError error) {
        super(error.getMessage());
        this.error = error;
    }

    public ParamError getError() {
        return error;
    }

    public int getCode() {
        return error.getCode();
    }

    public int getHttpStatus() {
        return error.getHttpStatus();
    }
}
