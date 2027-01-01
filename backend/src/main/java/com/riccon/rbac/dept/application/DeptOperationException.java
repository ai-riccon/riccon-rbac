package com.riccon.rbac.dept.application;

import com.riccon.rbac.dept.domain.DeptError;

/**
 * 部门操作应用层异常：向接口层暴露业务错误码、HTTP 状态与可读消息，不泄露领域内部类型。
 */
public class DeptOperationException extends RuntimeException {

    private final int code;
    private final int httpStatus;

    public DeptOperationException(DeptError error) {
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
