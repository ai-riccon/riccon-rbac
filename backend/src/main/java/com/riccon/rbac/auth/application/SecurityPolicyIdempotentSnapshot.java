package com.riccon.rbac.auth.application;

/**
 * 安全策略保存幂等响应快照：使用不含敏感关键字 token 的逻辑字段名，避免平台幂等敏感键过滤器剔除
 * password/captcha 业务字段，并在重放时还原完整 9 项策略与 version。
 */
public record SecurityPolicyIdempotentSnapshot(
        int minLength,
        int maxLength,
        int requiredCategories,
        int expireDays,
        int idleMinutes,
        int absoluteHours,
        int codeExpireMinutes,
        int failThreshold,
        int lockMinutes,
        int version) {

    public static SecurityPolicyIdempotentSnapshot from(SecurityPolicyView view) {
        return new SecurityPolicyIdempotentSnapshot(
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

    public SecurityPolicyView toView() {
        return new SecurityPolicyView(
                minLength,
                maxLength,
                requiredCategories,
                expireDays,
                idleMinutes,
                absoluteHours,
                codeExpireMinutes,
                failThreshold,
                lockMinutes,
                version);
    }
}
