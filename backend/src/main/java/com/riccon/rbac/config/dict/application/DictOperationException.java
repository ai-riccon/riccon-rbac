package com.riccon.rbac.config.dict.application;

import com.riccon.rbac.config.dict.domain.DictError;

/**
 * 字典业务应用层异常：携带业务错误码、HTTP 状态与中文提示，由接口层异常处理器转换为统一响应信封。
 */
public class DictOperationException extends RuntimeException {

    private final int code;
    private final int httpStatus;

    public DictOperationException(DictError error) {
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
