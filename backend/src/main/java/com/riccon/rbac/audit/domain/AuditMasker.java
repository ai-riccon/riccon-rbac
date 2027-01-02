package com.riccon.rbac.audit.domain;

/**
 * 审计查询展示层脱敏规则：账号保留首末字符、长度不足 3 全部 ***，姓名保留首字符其余 *。
 */
public final class AuditMasker {

    private static final String ALL_MASKED = "***";
    private static final int MIN_ACCOUNT_LENGTH = 3;

    private AuditMasker() {
    }

    /** 登录账号脱敏：空值返回空串，长度不足 3 返回 ***，否则保留首末字符中间固定 ***。 */
    public static String maskLoginAccount(String loginAccount) {
        if (loginAccount == null || loginAccount.isEmpty()) {
            return "";
        }
        if (loginAccount.length() < MIN_ACCOUNT_LENGTH) {
            return ALL_MASKED;
        }
        return loginAccount.charAt(0) + ALL_MASKED + loginAccount.charAt(loginAccount.length() - 1);
    }

    /** 姓名脱敏：空值返回空串，保留首字符，其余字符替换为 *。 */
    public static String maskRealName(String realName) {
        if (realName == null || realName.isEmpty()) {
            return "";
        }
        if (realName.length() == 1) {
            return realName;
        }
        return realName.charAt(0) + "*".repeat(realName.length() - 1);
    }

    /** 用户对象名称快照脱敏：非空按姓名规则处理，空值保持空串。 */
    public static String maskUserTargetName(String targetName) {
        if (targetName == null || targetName.isEmpty()) {
            return "";
        }
        return maskRealName(targetName);
    }
}
