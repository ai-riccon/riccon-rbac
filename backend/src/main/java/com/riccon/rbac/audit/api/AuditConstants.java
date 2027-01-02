package com.riccon.rbac.audit.api;

/**
 * 审计与登录日志事件类型、结果与模块编码常量，取值与 DB-RBAC-001 字段注释一致。
 */
public final class AuditConstants {

    public static final int LOGIN_EVENT_SUCCESS = 1;
    public static final int LOGIN_EVENT_FAILURE = 2;
    public static final int LOGIN_EVENT_LOGOUT = 3;
    public static final int LOGIN_EVENT_FORCE_LOGOUT = 4;

    public static final int RESULT_SUCCESS = 1;
    public static final int RESULT_FAILURE = 2;

    public static final int MODULE_AUTH = 1;
    public static final int MODULE_AUDIT = 7;
    public static final int OPERATION_CREATE = 1;
    public static final int OPERATION_UPDATE = 2;
    public static final int OPERATION_DELETE = 3;
    public static final int OPERATION_ENABLE = 4;
    public static final int OPERATION_DISABLE = 5;
    public static final int OPERATION_ASSIGN_PERMISSION = 6;
    public static final int OPERATION_UPDATE_DATA_SCOPE = 7;
    public static final int OPERATION_RESET_PASSWORD = 8;
    public static final int OPERATION_UPDATE_SECURITY_POLICY = 9;
    public static final int OPERATION_FORCE_LOGOUT = 10;
    public static final int OPERATION_CHANGE_PASSWORD = 11;
    public static final int OPERATION_VIEW_FULL_INFO = 12;
    public static final int OPERATION_EXPORT = 13;

    public static final int TARGET_USER = 1;
    public static final int TARGET_ROLE = 2;
    public static final int TARGET_MENU = 3;
    public static final int TARGET_DEPT = 4;
    public static final int TARGET_DICT_TYPE = 5;
    public static final int TARGET_DICT_ITEM = 6;
    public static final int TARGET_PARAM = 7;
    public static final int TARGET_SECURITY_POLICY = 8;
    public static final int TARGET_AUDIT_LOG = 9;
    public static final int TARGET_SESSION = 10;

    private AuditConstants() {
    }
}
