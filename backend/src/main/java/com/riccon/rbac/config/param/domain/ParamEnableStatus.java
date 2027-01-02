package com.riccon.rbac.config.param.domain;

import java.util.Optional;

/**
 * 参数状态枚举，对应 config_param.enable_status 编码 1/2 与接口大写字符串。
 */
public enum ParamEnableStatus {

    ENABLED(1, "ENABLED"),
    DISABLED(2, "DISABLED");

    private final int code;
    private final String label;

    ParamEnableStatus(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public int code() {
        return code;
    }

    public String label() {
        return label;
    }

    public static ParamEnableStatus fromCode(int code) {
        for (ParamEnableStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        throw new IllegalArgumentException("未知参数状态编码: " + code);
    }

    public static Optional<ParamEnableStatus> parseLabel(String label) {
        if (label == null) {
            return Optional.empty();
        }
        for (ParamEnableStatus status : values()) {
            if (status.label.equals(label)) {
                return Optional.of(status);
            }
        }
        return Optional.empty();
    }
}
