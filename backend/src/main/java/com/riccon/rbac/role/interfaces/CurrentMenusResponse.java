package com.riccon.rbac.role.interfaces;

import java.util.List;

/**
 * 当前用户可见菜单与按钮树响应体（API-RBAC-003-13）。
 */
public record CurrentMenusResponse(List<AuthorizationMenuNodeResponse> menus) {

    public CurrentMenusResponse {
        menus = menus == null ? List.of() : List.copyOf(menus);
    }
}
