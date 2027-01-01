package com.riccon.rbac.auth.domain;

/**
 * 安全策略领域规则异常：携带包含具体非法字段的提示信息，非法参数拒绝保存且保持原值。
 */
public class SecurityPolicyRuleException extends RuntimeException {

    public SecurityPolicyRuleException(String message) {
        super(message);
    }
}
