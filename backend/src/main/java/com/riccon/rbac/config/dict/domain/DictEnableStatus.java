package com.riccon.rbac.config.dict.domain;

import java.util.Optional;

/**
 * 字典类型与字典项状态枚举，对应 config_dict_type/config_dict_item.enable_status 编码 1/2 与接口大写字符串。
 */
public enum DictEnableStatus {

    ENABLED(1, "ENABLED"),
    DISABLED(2, "DISABLED");

    private final int code;
    private final String label;

    DictEnableStatus(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public int code() {
        return code;
    }

    public String label() {
        return label;
    }

    public static DictEnableStatus fromCode(int code) {
        for (DictEnableStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        throw new IllegalArgumentException("未知字典状态编码: " + code);
    }

    public static Optional<DictEnableStatus> parseLabel(String label) {
        if (label == null) {
            return Optional.empty();
        }
        for (DictEnableStatus status : values()) {
            if (status.label.equals(label)) {
                return Optional.of(status);
            }
        }
        return Optional.empty();
    }
}
