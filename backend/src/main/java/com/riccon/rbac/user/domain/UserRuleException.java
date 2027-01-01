package com.riccon.rbac.user.domain;

/**
 * 用户领域规则异常：携带 UserError 错误码与契约消息。
 */
public class UserRuleException extends RuntimeException {

    private final UserError error;

    public UserRuleException(UserError error) {
        super(error.getMessage());
        this.error = error;
    }

    public UserError getError() {
        return error;
    }
}
