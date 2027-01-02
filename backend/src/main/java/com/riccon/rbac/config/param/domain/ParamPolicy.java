package com.riccon.rbac.config.param.domain;

/**
 * 参数领域不变量：名称与参数值必填（空白拒绝），参数编码创建后不可修改。
 */
public final class ParamPolicy {

    private ParamPolicy() {
    }

    public static void requireName(String paramName) {
        if (paramName == null || paramName.isBlank()) {
            throw new ParamRuleException(ParamError.PARAM_NAME_REQUIRED);
        }
    }

    public static void requireValue(String paramValue) {
        if (paramValue == null || paramValue.isBlank()) {
            throw new ParamRuleException(ParamError.PARAM_VALUE_REQUIRED);
        }
    }

    public static void validateCodeUnchanged(String existingCode, String requestedCode) {
        if (requestedCode != null && !requestedCode.equals(existingCode)) {
            throw new ParamRuleException(ParamError.PARAM_CODE_IMMUTABLE);
        }
    }
}
