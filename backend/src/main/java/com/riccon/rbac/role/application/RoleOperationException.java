package com.riccon.rbac.role.application;

import com.riccon.rbac.role.domain.RoleError;

/**
 * 角色操作应用层异常：向接口层暴露业务错误码、HTTP 状态与契约消息。
 */
public class RoleOperationException extends RuntimeException {

    private final int code;
    private final int httpStatus;

    public RoleOperationException(RoleError error) {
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
