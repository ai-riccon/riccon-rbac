package com.riccon.rbac.menu.api;

import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * MOD-MENU 公开的菜单生效状态与权限项元数据查询接口（IF-MENU-06）。
 */
public interface MenuQueryApi {

    /**
     * 查询全部未删除菜单节点（目录/菜单/按钮）的完整元数据与实时生效状态。
     * 调用方仅可将 effective=true 且类型为 MENU/BUTTON、权限标识非空的节点作为生效权限项；
     * 目录与停用/非生效节点仅用于祖先层级保留与生效状态计算，不缓存授权结果。
     *
     * @return 全部未删除菜单节点明细列表；无节点返回空列表
     */
    List<MenuNodeDetails> findAllNodes();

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

    /**
     * 按菜单节点标识集合批量查询权限项元数据与当前生效状态。
     * 仅返回传入标识中未删除且类型为 MENU/BUTTON 的节点，目录与不存在节点不返回；
     * 停用节点或存在停用祖先的节点返回 effective=false，不缓存授权结果。
     *
     * @param menuIds 菜单节点标识集合，可为空
     * @return 匹配的菜单或按钮权限项元数据列表；无匹配返回空列表
     */
    List<MenuPermissionNode> findPermissionNodesByIds(Collection<Long> menuIds);
}
