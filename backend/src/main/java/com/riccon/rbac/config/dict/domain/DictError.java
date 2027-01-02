package com.riccon.rbac.config.dict.domain;

/**
 * 字典管理业务错误码（160001 至 160008、160014），编码、HTTP 状态与提示信息与 API-RBAC-006 一致。
 */
public enum DictError {

    DICT_TYPE_CODE_EXISTS(160001, 409, "字典类型编码已存在"),
    DICT_TYPE_CODE_IMMUTABLE(160002, 400, "字典类型编码不可修改"),
    DICT_ITEM_VALUE_EXISTS(160003, 409, "字典项值已存在"),
    DICT_ITEM_VALUE_REQUIRED(160004, 400, "字典项值必填"),
    DICT_ITEM_LABEL_REQUIRED(160005, 400, "标签必填"),
    DICT_ITEM_DISPLAY_ORDER_INVALID(160006, 400, "显示顺序必须为正整数"),
    DICT_TYPE_HAS_ITEMS(160007, 409, "存在字典项，不可删除"),
    CONFIG_STATUS_INVALID(160008, 400, "状态取值非法"),
    DICT_TYPE_NAME_REQUIRED(160014, 400, "名称必填");

    private final int code;
    private final int httpStatus;
    private final String message;

    DictError(int code, int httpStatus, String message) {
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
