package com.riccon.rbac.menu.domain;

import java.util.Optional;

/**
 * 菜单节点状态：启用与停用，对应 menu_node.enable_status 数据库编码 1/2 与接口大写字符串编码。
 */
public enum MenuEnableStatus {

    ENABLED(1, "ENABLED"),
    DISABLED(2, "DISABLED");

    private final int code;
    private final String label;

    MenuEnableStatus(int code, String label) {
        this.code = code;
        this.label = label;
    }

    /**
     * 返回数据库存储编码。
     *
     * @return 1 启用、2 停用
     */
    public int code() {
        return code;
    }

    /**
     * 返回接口契约使用的枚举字符串编码。
     *
     * @return ENABLED/DISABLED
     */
    public String label() {
        return label;
    }

    /**
     * 按接口枚举字符串编码解析节点状态。
     *
     * @param label 枚举字符串编码
     * @return 匹配的状态，非法或空返回空
     */
    public static Optional<MenuEnableStatus> parseLabel(String label) {
        if (label == null) {
            return Optional.empty();
        }
        for (MenuEnableStatus status : values()) {
            if (status.label.equals(label)) {
                return Optional.of(status);
            }
        }
        return Optional.empty();
    }

    /**
     * 按数据库编码解析节点状态。
     *
     * @param code 数据库编码
     * @return 匹配的状态
     * @throws IllegalArgumentException 编码未登记时抛出
     */
    public static MenuEnableStatus fromCode(int code) {
        for (MenuEnableStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        throw new IllegalArgumentException("未知菜单节点状态编码: " + code);
    }
}
