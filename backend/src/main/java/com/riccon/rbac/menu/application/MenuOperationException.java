package com.riccon.rbac.menu.application;

import com.riccon.rbac.menu.domain.MenuError;

/**
 * 菜单业务操作异常：由应用层翻译领域规则错误形成，接口层按错误码与 HTTP 状态输出统一响应信封。
 */
public class MenuOperationException extends RuntimeException {

    private final int code;
    private final int httpStatus;

    public MenuOperationException(MenuError error) {
        super(error.getMessage());
        this.code = error.getCode();
        this.httpStatus = error.getHttpStatus();
    }

    /**
     * 返回业务错误码。
     *
     * @return 六位业务错误码
     */
    public int getCode() {
        return code;
    }

    /**
     * 返回契约对应的 HTTP 状态码。
     *
     * @return HTTP 状态码
     */
    public int getHttpStatus() {
        return httpStatus;
    }
}
