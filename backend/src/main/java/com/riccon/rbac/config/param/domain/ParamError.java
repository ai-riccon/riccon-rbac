package com.riccon.rbac.config.param.domain;

/**
 * 参数管理业务错误码（160008 至 160013），编码、HTTP 状态与提示信息与 API-RBAC-006 一致。
 */
public enum ParamError {

    CONFIG_STATUS_INVALID(160008, 400, "状态取值非法"),
    PARAM_CODE_EXISTS(160009, 409, "参数编码已存在"),
    PARAM_CODE_IMMUTABLE(160010, 400, "参数编码不可修改"),
    PARAM_NAME_REQUIRED(160011, 400, "参数名称必填"),
    PARAM_VALUE_REQUIRED(160012, 400, "参数值必填"),
    PARAM_DISABLED(160013, 409, "参数已停用");

    private final int code;
    private final int httpStatus;
    private final String message;

    ParamError(int code, int httpStatus, String message) {
        this.code = code;
        this.httpStatus = httpStatus;
        this.message = message;
    }

    public int getCode() {
        return code;
    }

    public int getHttpStatus() {
        return httpStatus;
    }

    public String getMessage() {
        return message;
    }
}
