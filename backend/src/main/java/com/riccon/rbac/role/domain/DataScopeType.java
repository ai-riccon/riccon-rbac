package com.riccon.rbac.role.domain;

import java.util.Optional;

/**
 * 角色数据范围类型枚举，对应 role_info.data_scope_type 数据库编码 1 至 5 与接口大写字符串编码。
 */
public enum DataScopeType {

    ALL(1, "ALL"),
    DEPT_AND_CHILDREN(2, "DEPT_AND_CHILDREN"),
    DEPT(3, "DEPT"),
    SELF(4, "SELF"),
    CUSTOM(5, "CUSTOM");

    private final int code;
    private final String label;

    DataScopeType(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public int code() {
        return code;
    }

    public String label() {
        return label;
    }

    public static DataScopeType fromCode(int code) {
        for (DataScopeType type : values()) {
            if (type.code == code) {
                return type;
            }
        }
        throw new IllegalArgumentException("未知数据范围类型编码: " + code);
    }

    public static Optional<DataScopeType> parseLabel(String label) {
        if (label == null) {
            return Optional.empty();
        }
        for (DataScopeType type : values()) {
            if (type.label.equals(label)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }
}
