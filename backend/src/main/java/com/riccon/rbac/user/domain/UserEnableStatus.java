package com.riccon.rbac.user.domain;

import java.util.Optional;

/**
 * 用户账号状态枚举，对应 user_account.enable_status 1/2 与接口 ENABLED/DISABLED。
 */
public enum UserEnableStatus {

    ENABLED(1, "ENABLED"),
    DISABLED(2, "DISABLED");

    private final int code;
    private final String label;

    UserEnableStatus(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public int code() {
        return code;
    }

    public String label() {
        return label;
    }

    public static UserEnableStatus fromCode(int code) {
        for (UserEnableStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        throw new IllegalArgumentException("未知用户状态编码: " + code);
    }

    public static Optional<UserEnableStatus> parseLabel(String label) {
        if (label == null) {
            return Optional.empty();
        }
        for (UserEnableStatus status : values()) {
            if (status.label.equals(label)) {
                return Optional.of(status);
            }
        }
        return Optional.empty();
    }
}
