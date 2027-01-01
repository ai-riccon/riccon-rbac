package com.riccon.rbac.menu.domain;

/**
 * 菜单管理业务规则错误码（140001 至 140012），与 API-RBAC-004 登记的错误码及 HTTP 状态一致。
 */
public enum MenuError {

    PERMISSION_CODE_REQUIRED(140001, 400, "权限标识必填"),
    PERMISSION_CODE_EXISTS(140002, 409, "权限标识已存在"),
    SIBLING_NAME_EXISTS(140003, 409, "同级名称已存在"),
    DISPLAY_ORDER_NOT_POSITIVE(140004, 400, "显示顺序必须为正整数"),
    PARENT_NOT_FOUND(140005, 400, "上级节点不存在"),
    BUTTON_PARENT_MUST_BE_MENU(140006, 400, "按钮上级必须为菜单"),
    HIERARCHY_MISMATCH(140007, 400, "节点类型与上级层级不匹配"),
    MENU_TYPE_IMMUTABLE(140008, 400, "节点类型不可修改"),
    MOVE_TO_SELF_OR_DESCENDANT(140009, 400, "不可移动到自身或下级节点"),
    CHILDREN_EXIST(140010, 409, "存在子节点，不可删除"),
    BUTTON_CANNOT_HAVE_CHILDREN(140011, 400, "按钮不可包含子节点"),
    DIRECTORY_PERMISSION_NOT_ALLOWED(140012, 400, "目录不得设置权限标识");

    private final int code;
    private final int httpStatus;
    private final String message;

    MenuError(int code, int httpStatus, String message) {
        this.code = code;
        this.httpStatus = httpStatus;
        this.message = message;
    }

    /**
     * 返回六位业务错误码。
     *
     * @return 业务错误码
     */
    public int getCode() {
        return code;
    }

    /**
     * 返回契约对应的 HTTP 状态码。
     *
     * @return HTTP 状态码
     */
    public int getHttpStatus() {
        return httpStatus;
    }

    /**
     * 返回面向调用方的业务错误提示。
     *
     * @return 错误提示
     */
    public String getMessage() {
        return message;
    }
}
