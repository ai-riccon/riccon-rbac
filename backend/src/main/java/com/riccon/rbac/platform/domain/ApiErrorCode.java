package com.riccon.rbac.platform.domain;

/**
 * 平台统一六位业务错误码及对应 HTTP 状态与默认提示信息。
 */
public enum ApiErrorCode {

    OK(0, 200, "success"),
    COMMON_INVALID_PARAM(100001, 400, "请求参数不合法"),
    COMMON_UNAUTHORIZED(100002, 401, "未认证或凭证已过期"),
    COMMON_FORBIDDEN(100003, 403, "无操作权限"),
    COMMON_NOT_FOUND(100004, 404, "资源不存在"),
    COMMON_CONFLICT(100005, 409, "资源状态冲突"),
    COMMON_IDEMPOTENCY_KEY_MISMATCH(100006, 409, "幂等键对应的请求参数不一致"),
    COMMON_SERVICE_BUSY(100007, 500, "系统繁忙，请稍后重试"),
    COMMON_AUDIT_WRITE_FAILED(100008, 500, "操作审计记录写入失败，操作未完成"),
    COMMON_INTERNAL_ERROR(100500, 500, "系统内部错误"),
    AUTH_CAPTCHA_INVALID(110001, 400, "验证码无效或已过期"),
    AUTH_BAD_CREDENTIALS(110002, 401, "账号或密码错误"),
    AUTH_ACCOUNT_DISABLED(110003, 401, "账号已停用"),
    AUTH_ACCOUNT_LOCKED(110004, 401, "账号已锁定，剩余 {remainingMinutes} 分钟"),
    AUTH_RATE_LIMITED(110005, 429, "请求过于频繁，请稍后重试"),
    AUTH_PASSWORD_TOO_SHORT(110008, 400, "密码长度不满足要求"),
    AUTH_PASSWORD_TOO_LONG(110009, 400, "密码长度超出上限"),
    AUTH_PASSWORD_CATEGORY_INSUFFICIENT(110010, 400, "密码字符类别数量不足"),
    AUTH_PASSWORD_EXPIRED(110006, 403, "密码已过期，请先修改密码"),
    AUTH_PASSWORD_CHANGE_REQUIRED(110007, 403, "须先修改密码"),
    CONFIG_PARAM_DISABLED(160013, 400, "参数已停用，不返回参数值");

    private final int code;
    private final int httpStatus;
    private final String message;

    ApiErrorCode(int code, int httpStatus, String message) {
        this.code = code;
        this.httpStatus = httpStatus;
        this.message = message;
    }

    public int getCode() {
        return code;
    }

    public int getHttpStatus() {
        return httpStatus;
    }

    public String getMessage() {
        return message;
    }
}
