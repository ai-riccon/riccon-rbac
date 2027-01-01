package com.riccon.rbac.role.application.permission;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riccon.rbac.menu.api.MenuNodeDetails;
import com.riccon.rbac.menu.api.MenuQueryApi;
import com.riccon.rbac.role.domain.Role;
import com.riccon.rbac.role.domain.RoleEnableStatus;
import com.riccon.rbac.role.domain.RoleRepository;
import com.riccon.rbac.user.api.UserAccessInfo;
import com.riccon.rbac.user.api.UserQueryApi;

/**
 * 当前用户权限实时求值服务：每次请求实时读取用户、启用角色、role_menu 与 IF-MENU-06 全量节点，
 * 权限集合查询、单权限校验与可见菜单树共用同一计算口径，不缓存授权结果，依赖异常向上抛出由调用方默认拒绝。
 */
@Service
public class PermissionEvaluationService {

    private static final String MENU_TYPE_MENU = "MENU";
    private static final String MENU_TYPE_BUTTON = "BUTTON";

    private final UserQueryApi userQueryApi;
    private final RoleRepository roleRepository;
    private final MenuQueryApi menuQueryApi;

    public PermissionEvaluationService(
            UserQueryApi userQueryApi, RoleRepository roleRepository, MenuQueryApi menuQueryApi) {
        this.userQueryApi = userQueryApi;
        this.roleRepository = roleRepository;
        this.menuQueryApi = menuQueryApi;
    }

    /**
     * 实时计算用户当前权限快照。
     *
     * @param userId 认证上下文中的用户标识
     * @return 权限快照；用户不存在或停用时返回默认拒绝快照
     */
    @Transactional(readOnly = true)
    public PermissionSnapshot evaluate(long userId) {
        Optional<UserAccessInfo> accessOptional = userQueryApi.findAccessByUserId(userId);
        if (accessOptional.isEmpty() || !accessOptional.get().isEnabled()) {
            return PermissionSnapshot.inactive();
        }
        UserAccessInfo access = accessOptional.get();
        if (access.roleIds() == null || access.roleIds().isEmpty()) {
            return new PermissionSnapshot(true, false, List.of(), List.of());
        }
        List<Role> enabledRoles = roleRepository.findActiveByIds(access.roleIds()).stream()
                .filter(role -> role.enableStatus() == RoleEnableStatus.ENABLED)
                .toList();
        if (enabledRoles.isEmpty()) {
            return new PermissionSnapshot(true, false, List.of(), List.of());
        }
        boolean builtin = enabledRoles.stream().anyMatch(Role::builtin);
        List<MenuNodeDetails> menuNodes = menuQueryApi.findAllNodes();
        if (builtin) {
            Set<String> codes = new TreeSet<>();
            for (MenuNodeDetails node : menuNodes) {
                collectPermissionCode(node, codes);
            }
            return new PermissionSnapshot(true, true, List.copyOf(codes), menuNodes);
        }
        Map<Long, List<Long>> menuIdsByRole = roleRepository.findMenuIdsByRoleIds(
                enabledRoles.stream().map(Role::id).toList());
        Set<Long> grantedMenuIds = new HashSet<>();
        for (List<Long> menuIds : menuIdsByRole.values()) {
            if (menuIds != null) {
                grantedMenuIds.addAll(menuIds);
            }
        }
        Map<Long, MenuNodeDetails> nodesById = new HashMap<>();
        for (MenuNodeDetails node : menuNodes) {
            nodesById.putIfAbsent(node.menuId(), node);
        }
        Set<String> codes = new TreeSet<>();
        for (Long menuId : grantedMenuIds) {
            MenuNodeDetails node = nodesById.get(menuId);
            if (node != null) {
                collectPermissionCode(node, codes);
            }
        }
        return new PermissionSnapshot(true, false, List.copyOf(codes), menuNodes);
    }

    private void collectPermissionCode(MenuNodeDetails node, Set<String> target) {
        if (!node.effective()) {
            return;
        }
        if (!MENU_TYPE_MENU.equals(node.menuType()) && !MENU_TYPE_BUTTON.equals(node.menuType())) {
            return;
        }
        String permissionCode = node.permissionCode();
        if (permissionCode != null && !permissionCode.isBlank()) {
            target.add(permissionCode);
        }
    }
}
