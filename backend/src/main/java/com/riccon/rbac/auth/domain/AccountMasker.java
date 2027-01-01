package com.riccon.rbac.auth.domain;

/**
 * 登录响应默认脱敏规则：账号保留首末字符，姓名保留首字符。
 */
public final class AccountMasker {

    private static final String ALL_MASKED = "***";

    private AccountMasker() {
    }

    /**
     * 登录账号脱敏：长度不足 3 全部显示 ***，否则保留首末字符中间固定为 ***。
     */
    public static String maskLoginAccount(String loginAccount) {
        if (loginAccount == null || loginAccount.isEmpty()) {
            return "";
        }
        if (loginAccount.length() < 3) {
            return ALL_MASKED;
        }
        return loginAccount.charAt(0) + "***" + loginAccount.charAt(loginAccount.length() - 1);
    }

    /**
     * 姓名脱敏：保留首字符，其余字符替换为 *。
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
