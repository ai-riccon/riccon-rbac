package com.riccon.rbac.role.domain;

/**
 * 角色领域规则异常：携带 RoleError 错误码、HTTP 状态与契约消息。
 */
public class RoleRuleException extends RuntimeException {

    private final RoleError error;

    public RoleRuleException(RoleError error) {
        super(error.getMessage());
        this.error = error;
    }

    public RoleError getError() {
        return error;
    }
}
