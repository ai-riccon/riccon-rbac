package com.riccon.rbac.role.interfaces;

import java.util.List;

/**
 * 当前用户可见菜单与按钮树节点响应体（API-RBAC-003-13）。
 */
public record AuthorizationMenuNodeResponse(
        String menuId,
        String parentId,
        String menuName,
        String menuType,
        String permissionCode,
        int displayOrder,
        String enableStatus,
        int version,
        String createTime,
        List<AuthorizationMenuNodeResponse> children) {

    public AuthorizationMenuNodeResponse {
        children = children == null ? List.of() : List.copyOf(children);
    }
}
