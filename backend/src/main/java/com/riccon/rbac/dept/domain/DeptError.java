package com.riccon.rbac.dept.domain;

/**
 * 部门管理业务错误码（150001 至 150009），与 API-RBAC-005 登记的错误码和 HTTP 状态一致。
 */
public enum DeptError {

    DUPLICATE_SIBLING_NAME(150001, 409, "同级部门名称已存在"),
    PARENT_NOT_FOUND(150002, 400, "上级部门不存在"),
    DISPLAY_ORDER_NOT_POSITIVE(150003, 400, "显示顺序必须为正整数"),
    ROOT_DELETE_FORBIDDEN(150004, 409, "根部门不可删除"),
    ROOT_PARENT_CHANGE_FORBIDDEN(150005, 409, "根部门不可调整上级"),
    CHILDREN_EXIST(150006, 409, "存在下级部门，不可删除"),
    USERS_EXIST(150007, 409, "存在关联用户，不可删除"),
    ROLE_DATA_SCOPE_REFERENCED(150008, 409, "被角色数据范围引用，不可删除"),
    MOVE_TO_SELF_OR_DESCENDANT(150009, 400, "不可移动到自身或下级部门");

    private final int code;
    private final int httpStatus;
    private final String message;

    DeptError(int code, int httpStatus, String message) {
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
