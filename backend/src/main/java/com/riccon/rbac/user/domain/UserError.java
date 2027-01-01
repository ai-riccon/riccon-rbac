package com.riccon.rbac.user.domain;

/**
 * 用户管理业务错误码（120001 至 120009），与 API-RBAC-002 一致。
 */
public enum UserError {

    LOGIN_ACCOUNT_EXISTS(120001, 409, "登录账号已存在"),
    LOGIN_ACCOUNT_IMMUTABLE(120002, 400, "登录账号不可修改"),
    INITIAL_ADMIN_CANNOT_DISABLE(120003, 409, "初始超级管理员账号不可停用"),
    INITIAL_ADMIN_CANNOT_DELETE(120004, 409, "初始超级管理员账号不可删除"),
    CANNOT_DELETE_CURRENT_USER(120005, 409, "不可删除当前登录用户"),
    DEPT_REQUIRED(120006, 400, "归属部门必填"),
    DEPT_NOT_FOUND(120007, 400, "归属部门不存在"),
    ROLE_DISABLED(120008, 400, "角色已停用"),
    ROLE_NOT_FOUND(120009, 400, "角色不存在");

    private final int code;
    private final int httpStatus;
    private final String message;

    UserError(int code, int httpStatus, String message) {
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
