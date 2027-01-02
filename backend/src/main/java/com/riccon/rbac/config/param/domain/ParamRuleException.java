package com.riccon.rbac.config.param.domain;

/**
 * 参数领域规则异常：携带业务错误枚举，由应用服务转换为接口异常。
 */
public class ParamRuleException extends RuntimeException {

    private final ParamError error;

    public ParamRuleException(ParamError error) {
        super(error.getMessage());
        this.error = error;
    }

    public ParamError getError() {
        return error;
    }
}
