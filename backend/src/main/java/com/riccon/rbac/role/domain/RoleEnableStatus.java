package com.riccon.rbac.role.domain;

import java.util.Optional;

/**
 * 角色状态枚举，对应 role_info.enable_status 数据库编码 1/2 与接口大写字符串编码。
 */
public enum RoleEnableStatus {

    ENABLED(1, "ENABLED"),
    DISABLED(2, "DISABLED");

    private final int code;
    private final String label;

    RoleEnableStatus(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public int code() {
        return code;
    }

    public String label() {
        return label;
    }

    public static RoleEnableStatus fromCode(int code) {
        for (RoleEnableStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        throw new IllegalArgumentException("未知角色状态编码: " + code);
    }

    public static Optional<RoleEnableStatus> parseLabel(String label) {
        if (label == null) {
            return Optional.empty();
        }
        for (RoleEnableStatus status : values()) {
            if (status.label.equals(label)) {
                return Optional.of(status);
            }
        }
        return Optional.empty();
    }
}
