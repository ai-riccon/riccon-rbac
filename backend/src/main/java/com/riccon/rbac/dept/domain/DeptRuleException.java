package com.riccon.rbac.dept.domain;

/**
 * 部门领域规则异常，携带部门业务错误码，由部门接口异常处理器转换为统一响应信封。
 */
public class DeptRuleException extends RuntimeException {

    private final DeptError error;

    public DeptRuleException(DeptError error) {
        super(error.getMessage());
        this.error = error;
    }

    public DeptError getError() {
        return error;
    }
}
