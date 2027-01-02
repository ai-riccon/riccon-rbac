package com.riccon.rbac.audit.domain;

import java.util.Map;

/**
 * 审计枚举编解码：统一处理模块、操作类型、对象类型、结果、登录事件与日志类型的字符串与数据库数字编码映射。
 */
public final class AuditEnumCodec {

    private static final Map<String, Integer> MODULES = Map.of(
            "AUTH", 1, "USER", 2, "ROLE", 3, "MENU", 4, "DEPT", 5, "CONFIG", 6, "AUDIT", 7);
    private static final Map<String, Integer> OPERATIONS = Map.ofEntries(
            Map.entry("CREATE", 1), Map.entry("UPDATE", 2), Map.entry("DELETE", 3),
            Map.entry("ENABLE", 4), Map.entry("DISABLE", 5), Map.entry("ASSIGN_PERMISSION", 6),
            Map.entry("UPDATE_DATA_SCOPE", 7), Map.entry("RESET_PASSWORD", 8),
            Map.entry("UPDATE_SECURITY_POLICY", 9), Map.entry("FORCE_LOGOUT", 10),
            Map.entry("CHANGE_PASSWORD", 11), Map.entry("VIEW_FULL_INFO", 12), Map.entry("EXPORT", 13));
    private static final Map<String, Integer> TARGETS = Map.ofEntries(
            Map.entry("USER", 1), Map.entry("ROLE", 2), Map.entry("MENU", 3), Map.entry("DEPT", 4),
            Map.entry("DICT_TYPE", 5), Map.entry("DICT_ITEM", 6), Map.entry("PARAM", 7),
            Map.entry("SECURITY_POLICY", 8), Map.entry("AUDIT_LOG", 9), Map.entry("SESSION", 10));
    private static final Map<String, Integer> RESULTS = Map.of("SUCCESS", 1, "FAILURE", 2);
    private static final Map<String, Integer> EVENTS = Map.of(
            "LOGIN_SUCCESS", 1, "LOGIN_FAILURE", 2, "LOGOUT", 3, "FORCE_LOGOUT", 4);
    private static final String[] MODULE_NAMES = {
        "", "AUTH", "USER", "ROLE", "MENU", "DEPT", "CONFIG", "AUDIT"};
    private static final String[] OPERATION_NAMES = {
        "", "CREATE", "UPDATE", "DELETE", "ENABLE", "DISABLE", "ASSIGN_PERMISSION", "UPDATE_DATA_SCOPE",
        "RESET_PASSWORD", "UPDATE_SECURITY_POLICY", "FORCE_LOGOUT", "CHANGE_PASSWORD", "VIEW_FULL_INFO",
        "EXPORT"};
    private static final String[] TARGET_NAMES = {
        "", "USER", "ROLE", "MENU", "DEPT", "DICT_TYPE", "DICT_ITEM", "PARAM", "SECURITY_POLICY",
        "AUDIT_LOG", "SESSION"};
    private static final String[] RESULT_NAMES = {"", "SUCCESS", "FAILURE"};
    private static final String[] EVENT_NAMES = {"", "LOGIN_SUCCESS", "LOGIN_FAILURE", "LOGOUT", "FORCE_LOGOUT"};

    private AuditEnumCodec() {
    }

    /** 解析操作审计模块类型筛选值，空白返回 null，非法值抛出 100001。 */
    public static Integer parseModuleType(String value) {
        return parse(MODULES, value);
    }

    /** 解析操作类型筛选值，空白返回 null，非法值抛出 100001。 */
    public static Integer parseOperationType(String value) {
        return parse(OPERATIONS, value);
    }

    /** 解析操作对象类型筛选值，空白返回 null，非法值抛出 100001。 */
    public static Integer parseTargetType(String value) {
        return parse(TARGETS, value);
    }

    /** 解析结果状态筛选值，空白返回 null，非法值抛出 100001。 */
    public static Integer parseResultStatus(String value) {
        return parse(RESULTS, value);
    }

    /** 解析登录事件类型筛选值，空白返回 null，非法值抛出 100001。 */
    public static Integer parseEventType(String value) {
        return parse(EVENTS, value);
    }

    /** 按数字编码返回模块类型字符串编码。 */
    public static String moduleTypeName(int code) {
        return nameOf(MODULE_NAMES, code);
    }

    /** 按数字编码返回操作类型字符串编码。 */
    public static String operationTypeName(int code) {
        return nameOf(OPERATION_NAMES, code);
    }

    /** 按数字编码返回对象类型字符串编码。 */
    public static String targetTypeName(int code) {
        return nameOf(TARGET_NAMES, code);
    }

    /** 按数字编码返回结果状态字符串编码。 */
    public static String resultStatusName(int code) {
        return nameOf(RESULT_NAMES, code);
    }

    /** 按数字编码返回登录事件字符串编码。 */
    public static String eventTypeName(int code) {
        return nameOf(EVENT_NAMES, code);
    }

    private static Integer parse(Map<String, Integer> mapping, String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        Integer code = mapping.get(raw.trim());
        if (code == null) {
            throw new AuditOperationException(AuditError.INVALID_PARAM);
        }
        return code;
    }

    private static String nameOf(String[] names, int code) {
        if (code <= 0 || code >= names.length) {
            throw new IllegalStateException("未知审计枚举编码: " + code);
        }
        return names[code];
    }
}
