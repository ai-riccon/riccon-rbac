package com.riccon.rbac.auth.application;

/**
 * 修改本人密码业务异常：原密码不正确返回 110011、两次输入的新密码不一致返回 110012，HTTP 400。
 */
public class PasswordChangeOperationException extends RuntimeException {

    public static final int OLD_PASSWORD_MISMATCH_CODE = 110011;
    public static final int CONFIRM_PASSWORD_MISMATCH_CODE = 110012;
    public static final int HTTP_STATUS = 400;

    private final int code;

    public PasswordChangeOperationException(int code, String message) {
        super(message);
        this.code = code;
    }

    /**
     * 构造原密码不正确异常（110011，原密码不正确）。
     */
    public static PasswordChangeOperationException oldPasswordMismatch() {
        return new PasswordChangeOperationException(OLD_PASSWORD_MISMATCH_CODE, "原密码不正确");
    }

    /**
     * 构造两次输入的新密码不一致异常（110012，两次输入的新密码不一致）。
     */
    public static PasswordChangeOperationException confirmPasswordMismatch() {
        return new PasswordChangeOperationException(CONFIRM_PASSWORD_MISMATCH_CODE, "两次输入的新密码不一致");
    }

    public int getCode() {
        return code;
    }

    public int getHttpStatus() {
        return HTTP_STATUS;
    }
}
