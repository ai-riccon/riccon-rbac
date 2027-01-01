package com.riccon.rbac.role.domain;

/**
 * 角色管理业务错误码（130001 至 130014），错误码、HTTP 状态与消息与 API-RBAC-003 一致。
 */
public enum RoleError {

    ROLE_NAME_EXISTS(130001, 409, "角色名称已存在"),
    ROLE_CODE_EXISTS(130002, 409, "角色编码已存在"),
    ROLE_CODE_IMMUTABLE(130003, 400, "角色编码不可修改"),
    BUILTIN_ROLE_IMMUTABLE(130004, 409, "内置角色不可修改"),
    BUILTIN_ROLE_CANNOT_DISABLE(130005, 409, "内置角色不可停用"),
    BUILTIN_ROLE_CANNOT_DELETE(130006, 409, "内置角色不可删除"),
    BUILTIN_ROLE_PERMISSION_IMMUTABLE(130007, 409, "内置角色不可修改其权限项"),
    ROLE_HAS_USERS(130008, 409, "角色存在关联用户，不可删除"),
    INVALID_PERMISSION_ITEM(130009, 400, "仅可分配生效状态的权限项"),
    CUSTOM_DEPT_REQUIRED(130010, 400, "自定义数据范围至少选择一个部门"),
    CUSTOM_DEPT_NOT_FOUND(130011, 400, "自定义数据范围部门不存在"),
    DATA_SCOPE_INVALID(130012, 400, "数据范围类型不合法"),
    ROLE_NAME_REQUIRED(130013, 400, "角色名称必填"),
    ROLE_CODE_REQUIRED(130014, 400, "角色编码必填");

    private final int code;
    private final int httpStatus;
    private final String message;

    RoleError(int code, int httpStatus, String message) {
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
