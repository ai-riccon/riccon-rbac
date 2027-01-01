package com.riccon.rbac.auth.domain;

/**
 * 登录失败日志的失败原因文案，与登录日志 failure_reason 字段口径一致。
 */
public enum LoginFailureReason {

    CAPTCHA_INVALID("验证码无效或已过期"),
    WRONG_PASSWORD("密码错误"),
    BAD_CREDENTIALS("账号或密码错误"),
    ACCOUNT_DISABLED("账号已停用"),
    ACCOUNT_LOCKED("账号已锁定"),
    RATE_LIMITED("请求过于频繁"),
    SERVICE_BUSY("系统繁忙");

    private final String reason;

    LoginFailureReason(String reason) {
        this.reason = reason;
    }

    public String getReason() {
        return reason;
    }
}
