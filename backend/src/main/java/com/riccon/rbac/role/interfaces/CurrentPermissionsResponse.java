package com.riccon.rbac.role.interfaces;

import java.util.List;

/**
 * 当前用户权限标识集合响应体（API-RBAC-003-09）。
 */
public record CurrentPermissionsResponse(List<String> permissionCodes) {

    public CurrentPermissionsResponse {
        permissionCodes = permissionCodes == null ? List.of() : List.copyOf(permissionCodes);
    }
}
