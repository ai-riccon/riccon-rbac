package com.riccon.rbac.menu.application;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;

import com.riccon.rbac.menu.domain.MenuNode;
import com.riccon.rbac.menu.domain.MenuTreeNode;

/**
 * 菜单领域树到应用出参视图的转换器：只做字段映射与 UTC+8 ISO 8601 时间格式化，不包含业务规则。
 */
final class MenuViewAssembler {

    private static final ZoneOffset BUSINESS_ZONE_OFFSET = ZoneOffset.ofHours(8);
    private static final DateTimeFormatter CREATE_TIME_FORMATTER = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

    private MenuViewAssembler() {
    }

    /**
     * 将领域树节点递归转换为接口响应视图。
     *
     * @param treeNode 领域树节点
     * @return 响应视图节点，children 为空时返回空列表
     */
    static MenuTreeNodeView toView(MenuTreeNode treeNode) {
        MenuNode node = treeNode.node();
        List<MenuTreeNodeView> children = treeNode.children().stream().map(MenuViewAssembler::toView).toList();
        return new MenuTreeNodeView(
                String.valueOf(node.id()),
                String.valueOf(node.parentId()),
                node.menuName(),
                node.menuType().label(),
                node.permissionCode(),
                node.displayOrder(),
                node.enableStatus().label(),
                node.version(),
                formatCreateTime(node.createTime()),
                children);
    }

    private static String formatCreateTime(LocalDateTime createTime) {
        if (createTime == null) {
            return "";
        }
        return OffsetDateTime.of(createTime, BUSINESS_ZONE_OFFSET).format(CREATE_TIME_FORMATTER);
    }
}
