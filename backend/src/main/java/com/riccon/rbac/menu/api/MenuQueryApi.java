package com.riccon.rbac.menu.api;

import java.util.Collection;
import java.util.Set;

/**
 * MOD-MENU 公开的菜单生效状态查询接口（IF-MENU-06）。
 */
public interface MenuQueryApi {

    /**
     * 判断菜单/按钮节点自身及其全部祖先是否均存在且启用。
     *
     * @param menuId 节点标识
     * @return 节点自身及全部祖先均启用时返回 true
     */
    boolean isEffective(long menuId);

    /**
     * 按权限标识集合查询生效的菜单/按钮节点标识。
     *
     * @param permissionCodes 权限标识集合
     * @return 生效节点标识集合
     */
    Set<Long> findEffectiveMenuIdsByPermissionCodes(Collection<String> permissionCodes);
}
