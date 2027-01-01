package com.riccon.rbac.menu.domain;

import java.time.LocalDateTime;

/**
 * 菜单树节点领域对象（MenuNode 聚合内部实体），以不可变值表达 menu_node 一行业务语义，
 * parent_id=0 表示虚拟根级。
 */
public record MenuNode(
        long id,
        long parentId,
        String menuName,
        MenuType menuType,
        String permissionCode,
        int displayOrder,
        MenuEnableStatus enableStatus,
        int version,
        LocalDateTime createTime) {

    /**
     * 判断节点自身状态是否为启用。
     *
     * @return 自身启用返回 true
     */
    public boolean isSelfEnabled() {
        return enableStatus == MenuEnableStatus.ENABLED;
    }
}
