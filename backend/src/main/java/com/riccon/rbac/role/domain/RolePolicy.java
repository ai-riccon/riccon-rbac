package com.riccon.rbac.role.domain;

import java.util.Collection;
import java.util.Set;

/**
 * 角色领域规则策略：名称/编码必填、内置角色保护、编码不可修改、权限项可分配校验与自定义部门必选。
 */
public final class RolePolicy {

    private RolePolicy() {
    }

    public static void requireRoleName(String roleName) {
        if (roleName == null || roleName.isBlank()) {
            throw new RoleRuleException(RoleError.ROLE_NAME_REQUIRED);
        }
    }

    public static void requireRoleCode(String roleCode) {
        if (roleCode == null || roleCode.isBlank()) {
            throw new RoleRuleException(RoleError.ROLE_CODE_REQUIRED);
        }
    }

    public static void validateEditable(Role role) {
        if (role.builtin()) {
            throw new RoleRuleException(RoleError.BUILTIN_ROLE_IMMUTABLE);
        }
    }

    public static void validateRoleCodeUnchanged(Role role, String requestedRoleCode) {
        if (requestedRoleCode != null && !requestedRoleCode.equals(role.roleCode())) {
            throw new RoleRuleException(RoleError.ROLE_CODE_IMMUTABLE);
        }
    }

    public static void validateStatusChange(Role role, RoleEnableStatus targetStatus) {
        if (role.builtin() && targetStatus == RoleEnableStatus.DISABLED) {
            throw new RoleRuleException(RoleError.BUILTIN_ROLE_CANNOT_DISABLE);
        }
    }

    public static void validateDelete(Role role, boolean hasActiveUsers) {
        if (role.builtin()) {
            throw new RoleRuleException(RoleError.BUILTIN_ROLE_CANNOT_DELETE);
        }
        if (hasActiveUsers) {
            throw new RoleRuleException(RoleError.ROLE_HAS_USERS);
        }
    }

    public static void validateMenuAssignment(Role role) {
        if (role.builtin()) {
            throw new RoleRuleException(RoleError.BUILTIN_ROLE_PERMISSION_IMMUTABLE);
        }
    }

    public static void validateDataScopeUpdate(Role role) {
        if (role.builtin()) {
            throw new RoleRuleException(RoleError.BUILTIN_ROLE_IMMUTABLE);
        }
    }

    public static void validateAssignableMenus(Collection<Long> requestedMenuIds, Set<Long> assignableMenuIds) {
        if (requestedMenuIds == null || requestedMenuIds.isEmpty()) {
            return;
        }
        if (assignableMenuIds == null || !assignableMenuIds.containsAll(requestedMenuIds)) {
            throw new RoleRuleException(RoleError.INVALID_PERMISSION_ITEM);
        }
    }

    public static void validateCustomDeptIds(DataScopeType dataScopeType, Collection<Long> deptIds) {
        if (dataScopeType == DataScopeType.CUSTOM && (deptIds == null || deptIds.isEmpty())) {
            throw new RoleRuleException(RoleError.CUSTOM_DEPT_REQUIRED);
        }
    }
}
