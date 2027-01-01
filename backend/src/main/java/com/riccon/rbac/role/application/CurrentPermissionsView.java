package com.riccon.rbac.role.application;

import java.util.List;

/**
 * 当前用户权限标识集合出参视图：去重、按字典升序排列；无启用角色为空数组。
 *
 * @param permissionCodes 当前用户生效权限标识集合
 */
public record CurrentPermissionsView(List<String> permissionCodes) {

    public CurrentPermissionsView {
        permissionCodes = permissionCodes == null ? List.of() : List.copyOf(permissionCodes);
    }
}
