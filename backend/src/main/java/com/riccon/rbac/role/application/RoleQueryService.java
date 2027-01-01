package com.riccon.rbac.role.application;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riccon.rbac.menu.api.MenuPermissionNode;
import com.riccon.rbac.menu.api.MenuQueryApi;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;
import com.riccon.rbac.role.domain.DataScopeType;
import com.riccon.rbac.role.domain.Role;
import com.riccon.rbac.role.domain.RoleEnableStatus;
import com.riccon.rbac.role.domain.RoleRepository;
import com.riccon.rbac.user.api.UserRoleQueryApi;

/**
 * 角色查询应用服务：编排 API-RBAC-003-01 列表分页查询与 API-RBAC-003-02 详情查询。
 */
@Service
public class RoleQueryService {

    private final RoleRepository roleRepository;
    private final UserRoleQueryApi userRoleQueryApi;
    private final MenuQueryApi menuQueryApi;

    public RoleQueryService(
            RoleRepository roleRepository, UserRoleQueryApi userRoleQueryApi, MenuQueryApi menuQueryApi) {
        this.roleRepository = roleRepository;
        this.userRoleQueryApi = userRoleQueryApi;
        this.menuQueryApi = menuQueryApi;
    }

    @Transactional(readOnly = true)
    public RolePageView listRoles(
            String roleName, String roleCode, String enableStatusText, Integer pageNum, Integer pageSize) {
        String normalizedName = RoleRequestParser.normalizeFilter(roleName, 64);
        String normalizedCode = RoleRequestParser.normalizeFilter(roleCode, 64);
        RoleEnableStatus status = RoleRequestParser.parseOptionalStatusFilter(enableStatusText);
        int[] paging = RoleRequestParser.parsePaging(pageNum, pageSize);
        long total = roleRepository.countActive(normalizedName, normalizedCode, status);
        if (total == 0L) {
            return new RolePageView(0L, List.of());
        }
        List<Role> roles = roleRepository.findActivePage(
                normalizedName, normalizedCode, status, paging[2], paging[1]);
        List<Long> roleIds = roles.stream().map(Role::id).toList();
        Map<Long, Long> userCounts = userRoleQueryApi.countActiveUsersByRoleIds(roleIds);
        Map<Long, List<Long>> deptIdsByRole = roleRepository.findCustomDeptIdsByRoleIds(roleIds);
        List<RoleItemView> items = new ArrayList<>();
        for (Role role : roles) {
            int userCount = safeCount(userCounts.get(role.id()));
            List<Long> deptIds = deptIdsByRole.getOrDefault(role.id(), List.of());
            items.add(RoleViewAssembler.toItem(role, deptIds, userCount));
        }
        return new RolePageView(total, items);
    }

    @Transactional(readOnly = true)
    public RoleDetailView getRoleDetail(String roleIdText) {
        long roleId = RoleRequestParser.parseRoleId(roleIdText);
        Role role = roleRepository.findActiveById(roleId)
                .orElseThrow(() -> new BusinessException(ApiErrorCode.COMMON_NOT_FOUND));
        List<Long> customDeptIds = role.dataScopeType() == DataScopeType.CUSTOM
                ? roleRepository.findCustomDeptIdsByRoleId(roleId)
                : List.of();
        int userCount = safeCount(userRoleQueryApi.countActiveUsersByRoleId(roleId));
        List<Long> menuIds = roleRepository.findMenuIdsByRoleId(roleId);
        List<MenuPermissionNode> permissionNodes = menuIds.isEmpty()
                ? List.of()
                : menuQueryApi.findPermissionNodesByIds(menuIds);
        return RoleViewAssembler.toDetail(role, customDeptIds, userCount, permissionNodes);
    }

    private int safeCount(Long count) {
        return count == null ? 0 : count.intValue();
    }
}
