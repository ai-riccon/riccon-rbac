package com.riccon.rbac.menu.domain;

import java.util.Optional;

/**
 * 菜单节点类型：目录、菜单与按钮，对应 menu_node.menu_type 数据库编码 1/2/3 与接口大写字符串编码。
 */
public enum MenuType {

    DIRECTORY(1, "DIRECTORY"),
    MENU(2, "MENU"),
    BUTTON(3, "BUTTON");

    private final int code;
    private final String label;

    MenuType(int code, String label) {
        this.code = code;
        this.label = label;
    }

    /**
     * 返回数据库存储编码。
     *
     * @return 1 目录、2 菜单、3 按钮
     */
    public int code() {
        return code;
    }

    /**
     * 返回接口契约使用的枚举字符串编码。
     *
     * @return DIRECTORY/MENU/BUTTON
     */
    public String label() {
        return label;
    }

    /**
     * 按接口枚举字符串编码解析节点类型。
     *
     * @param label 枚举字符串编码
     * @return 匹配的类型，非法或空返回空
     */
    public static Optional<MenuType> parseLabel(String label) {
        if (label == null) {
            return Optional.empty();
        }
        for (MenuType type : values()) {
            if (type.label.equals(label)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }

    /**
     * 按数据库编码解析节点类型。
     *
     * @param code 数据库编码
     * @return 匹配的类型
     * @throws IllegalArgumentException 编码未登记时抛出
     */
    public static MenuType fromCode(int code) {
        for (MenuType type : values()) {
            if (type.code == code) {
                return type;
            }
        }
        throw new IllegalArgumentException("未知菜单节点类型编码: " + code);
    }
}
