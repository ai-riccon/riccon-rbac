package com.riccon.rbac.auth.application;

import com.riccon.rbac.auth.domain.SecurityPolicy;

/**
 * 安全策略查询/保存结果视图：9 项策略当前值加策略集合乐观锁版本号。
 */
public record SecurityPolicyView(
        int passwordMinLength,
        int passwordMaxLength,
        int passwordRequiredCategories,
        int passwordExpireDays,
        int sessionIdleMinutes,
        int sessionAbsoluteHours,
        int captchaExpireMinutes,
        int loginFailThreshold,
        int loginLockMinutes,
        int version) {

    public static SecurityPolicyView from(SecurityPolicy policy, int version) {
        return new SecurityPolicyView(
                policy.passwordMinLength(),
                policy.passwordMaxLength(),
                policy.passwordRequiredCategories(),
                policy.passwordExpireDays(),
                policy.sessionIdleMinutes(),
                policy.sessionAbsoluteHours(),
                policy.captchaExpireMinutes(),
                policy.loginFailThreshold(),
                policy.loginLockMinutes(),
                version);
    }
}
