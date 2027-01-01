package com.riccon.rbac.role.application;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.riccon.rbac.menu.api.MenuPermissionNode;
import com.riccon.rbac.role.domain.DataScopeType;
import com.riccon.rbac.role.domain.Role;

/**
 * 角色领域对象到接口视图的转换器：仅做字段映射与 ID 字符串化，不包含业务判断。
 */
final class RoleViewAssembler {

    private RoleViewAssembler() {
    }

    static RoleItemView toItem(Role role, List<Long> customDeptIds, int userCount) {
        return new RoleItemView(
                String.valueOf(role.id()),
                role.roleName(),
                role.roleCode(),
                role.enableStatus().label(),
                role.dataScopeType().label(),
                deptIdStrings(role, customDeptIds),
                role.remark(),
                role.builtin(),
                userCount,
                role.version());
    }

    static RoleDetailView toDetail(
            Role role, List<Long> customDeptIds, int userCount, List<MenuPermissionNode> permissionNodes) {
        List<RolePermissionItemView> items = new ArrayList<>();
        if (permissionNodes != null) {
            List<MenuPermissionNode> sorted = new ArrayList<>(permissionNodes);
            sorted.sort(Comparator.comparingLong(MenuPermissionNode::menuId));
            for (MenuPermissionNode node : sorted) {
                items.add(new RolePermissionItemView(
                        String.valueOf(node.menuId()),
                        String.valueOf(node.parentId()),
                        node.menuName(),
                        node.menuType(),
                        node.permissionCode() == null ? "" : node.permissionCode()));
            }
        }
        return new RoleDetailView(
                String.valueOf(role.id()),
                role.roleName(),
                role.roleCode(),
                role.enableStatus().label(),
                role.dataScopeType().label(),
                deptIdStrings(role, customDeptIds),
                role.remark(),
                role.builtin(),
                userCount,
                role.version(),
                items);
    }

    private static List<String> deptIdStrings(Role role, List<Long> customDeptIds) {
        if (role.dataScopeType() != DataScopeType.CUSTOM || customDeptIds == null || customDeptIds.isEmpty()) {
            return List.of();
        }
        List<Long> sorted = new ArrayList<>(customDeptIds);
        sorted.sort(Comparator.naturalOrder());
        List<String> result = new ArrayList<>(sorted.size());
        for (Long deptId : sorted) {
            if (deptId != null) {
                result.add(String.valueOf(deptId));
            }
        }
        return result;
    }
}
