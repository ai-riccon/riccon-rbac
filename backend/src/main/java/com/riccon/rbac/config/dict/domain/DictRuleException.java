package com.riccon.rbac.config.dict.domain;

/**
 * 字典领域业务规则异常，携带 DictError；由应用层翻译为接口层业务异常。
 */
public class DictRuleException extends RuntimeException {

    private final DictError error;

    public DictRuleException(DictError error) {
        super(error.getMessage());
        this.error = error;
    }

    public DictError getError() {
        return error;
    }
}
