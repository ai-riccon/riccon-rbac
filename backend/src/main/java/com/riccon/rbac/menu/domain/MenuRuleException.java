package com.riccon.rbac.menu.domain;

/**
 * 菜单领域规则异常：携带 MenuError 错误码与契约提示，由应用层转换为接口异常。
 */
public class MenuRuleException extends RuntimeException {

    private final MenuError error;

    public MenuRuleException(MenuError error) {
        super(error.getMessage());
        this.error = error;
    }

    /**
     * 返回领域规则错误枚举。
     *
     * @return 菜单规则错误
     */
    public MenuError getError() {
        return error;
    }

    /**
     * 返回业务错误码。
     *
     * @return 六位业务错误码
     */
    public int getCode() {
        return error.getCode();
    }
}
