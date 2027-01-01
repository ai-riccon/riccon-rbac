package com.riccon.rbac.auth.interfaces;

import com.riccon.rbac.auth.application.SecurityPolicyView;

/**
 * 安全策略响应体（API-RBAC-001-06/07 SecurityPolicy）：9 项参数与集合乐观锁版本号。
 */
public record SecurityPolicyResponse(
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

    public static SecurityPolicyResponse from(SecurityPolicyView view) {
        return new SecurityPolicyResponse(
                view.passwordMinLength(),
                view.passwordMaxLength(),
                view.passwordRequiredCategories(),
                view.passwordExpireDays(),
                view.sessionIdleMinutes(),
                view.sessionAbsoluteHours(),
                view.captchaExpireMinutes(),
                view.loginFailThreshold(),
                view.loginLockMinutes(),
                view.version());
    }
}
