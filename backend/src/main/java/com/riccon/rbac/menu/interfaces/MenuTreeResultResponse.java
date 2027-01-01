package com.riccon.rbac.menu.interfaces;

import java.util.List;

/**
 * 菜单树查询响应数据（API-RBAC-004 MenuTreeResult）。
 */
public record MenuTreeResultResponse(List<MenuTreeNodeResponse> menus) {

    public MenuTreeResultResponse {
        menus = menus == null ? List.of() : List.copyOf(menus);
    }
}
