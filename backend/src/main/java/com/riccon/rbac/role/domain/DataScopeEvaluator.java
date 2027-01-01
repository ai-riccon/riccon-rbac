package com.riccon.rbac.role.domain;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.LongFunction;

/**
 * 数据范围合并与判定领域规则：启用角色并集、ALL/内置角色短路、SELF 收敛与 owner 无归属哨兵默认拒绝。
 */
public final class DataScopeEvaluator {

    private static final String NO_OWNER = "0";

    private DataScopeEvaluator() {
    }

    /**
     * 按启用角色数据范围并集计算用户数据范围。
     *
     * @param roles 用户关联角色（非启用角色忽略）
     * @param userDeptId 当前用户归属部门标识
     * @param subtreeProvider 本部门及子部门展开函数（IF-DEPT-05）
     * @param customDeptIdsByRole 角色自定义部门集合映射
     * @return 合并去重后的数据范围
     */
    public static EffectiveDataScope merge(
            Collection<Role> roles,
            long userDeptId,
            LongFunction<List<Long>> subtreeProvider,
            Map<Long, List<Long>> customDeptIdsByRole) {
        if (roles == null || roles.isEmpty()) {
            return EffectiveDataScope.empty();
        }
        List<Role> enabledRoles = roles.stream()
                .filter(role -> role != null && role.enableStatus() == RoleEnableStatus.ENABLED)
                .toList();
        if (enabledRoles.isEmpty()) {
            return EffectiveDataScope.empty();
        }
        if (enabledRoles.stream().anyMatch(Role::builtin)) {
            return EffectiveDataScope.full();
        }
        if (enabledRoles.stream().anyMatch(role -> role.dataScopeType() == DataScopeType.ALL)) {
            return EffectiveDataScope.full();
        }
        Set<Long> deptIds = new TreeSet<>();
        boolean hasSelf = false;
        for (Role role : enabledRoles) {
            switch (role.dataScopeType()) {
                case DEPT_AND_CHILDREN -> addPositive(deptIds, subtreeIds(subtreeProvider, userDeptId));
                case DEPT -> addPositive(deptIds, List.of(userDeptId));
                case CUSTOM -> addPositive(
                        deptIds,
                        customDeptIdsByRole == null
                                ? List.of()
                                : customDeptIdsByRole.getOrDefault(role.id(), List.of()));
                case SELF -> hasSelf = true;
                default -> {
                    // ALL 已在上方短路，内置角色已先行返回全部范围。
                }
            }
        }
        boolean includeSelf = hasSelf && (userDeptId <= 0L || !deptIds.contains(userDeptId));
        return new EffectiveDataScope(false, includeSelf, List.copyOf(deptIds));
    }

    /**
     * 按数据范围判定目标归属是否允许；ownerDeptId 与 ownerUserId 同时为 0 时最高优先级拒绝。
     *
     * @param scope 当前用户数据范围
     * @param currentUserId 当前用户标识
     * @param ownerDeptId 数据归属部门标识（0 为无归属）
     * @param ownerUserId 数据归属用户标识（0 为无归属）
     * @return 允许返回 true，否则返回 false
     */
    public static boolean allows(
            EffectiveDataScope scope, long currentUserId, String ownerDeptId, String ownerUserId) {
        String dept = ownerDeptId == null ? NO_OWNER : ownerDeptId;
        String user = ownerUserId == null ? NO_OWNER : ownerUserId;
        if (NO_OWNER.equals(dept) && NO_OWNER.equals(user)) {
            return false;
        }
        if (scope == null) {
            return false;
        }
        if (scope.all()) {
            return true;
        }
        if (scope.includeSelf() && user.equals(String.valueOf(currentUserId))) {
            return true;
        }
        if (!NO_OWNER.equals(dept)) {
            for (Long deptId : scope.deptIds()) {
                if (String.valueOf(deptId).equals(dept)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static List<Long> subtreeIds(LongFunction<List<Long>> provider, long userDeptId) {
        if (provider == null || userDeptId <= 0L) {
            return List.of();
        }
        List<Long> ids = provider.apply(userDeptId);
        return ids == null ? List.of() : ids;
    }

    private static void addPositive(Set<Long> target, Collection<Long> source) {
        if (source == null) {
            return;
        }
        for (Long deptId : source) {
            if (deptId != null && deptId > 0L) {
                target.add(deptId);
            }
        }
    }
}
