package com.riccon.rbac.user.domain;

/**
 * 用户登录账号与姓名默认脱敏规则。
 */
public final class UserFieldMasker {

    private static final String ALL_MASKED = "***";

    private UserFieldMasker() {
    }

    /**
     * 登录账号脱敏：保留首末字符，中间固定为 ***；长度不足 3 全部显示 ***。
     */
    public static String maskLoginAccount(String loginAccount) {
        if (loginAccount == null || loginAccount.isEmpty()) {
            return "";
        }
        if (loginAccount.length() < 3) {
            return ALL_MASKED;
        }
        return loginAccount.charAt(0) + ALL_MASKED + loginAccount.charAt(loginAccount.length() - 1);
    }

    /**
     * 姓名脱敏：保留首字符（姓氏），其余字符替换为 *。
     */
    public static String maskRealName(String realName) {
        if (realName == null || realName.isEmpty()) {
            return "";
        }
        if (realName.length() == 1) {
            return realName;
        }
        return realName.charAt(0) + "*".repeat(realName.length() - 1);
    }
}
