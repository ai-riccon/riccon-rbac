package com.riccon.rbac.role.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.LongFunction;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * 数据范围合并与判定领域规则单元测试，覆盖并集去重、SELF 收敛、空范围与 owner 无归属哨兵。
 */
class DataScopeEvaluatorTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2027, 1, 1, 10, 0);

    @Tag("AC-ROLE-02-09")
    @Test
    void mergeDeptAndSelfYieldsDeptScopeWithoutIncludeSelf() {
        EffectiveDataScope scope = DataScopeEvaluator.merge(
                List.of(role(1L, DataScopeType.DEPT, false), role(2L, DataScopeType.SELF, false)),
                10L,
                deptId -> List.of(deptId, 11L),
                Map.of());

        assertThat(scope.all()).isFalse();
        assertThat(scope.includeSelf()).isFalse();
        assertThat(scope.deptIds()).containsExactly(10L);
        assertThat(DataScopeEvaluator.allows(scope, 7L, "10", "7")).isTrue();
        assertThat(DataScopeEvaluator.allows(scope, 7L, "10", "8")).isTrue();
    }

    @Tag("AC-ROLE-02-10")
    @Test
    void mergeAnyAllRoleYieldsAllScope() {
        EffectiveDataScope scope = DataScopeEvaluator.merge(
                List.of(role(1L, DataScopeType.ALL, false), role(2L, DataScopeType.SELF, false)),
                10L,
                deptId -> List.of(deptId),
                Map.of());

        assertThat(scope.all()).isTrue();
        assertThat(scope.includeSelf()).isTrue();
        assertThat(scope.deptIds()).isEmpty();
        assertThat(DataScopeEvaluator.allows(scope, 7L, "999", "888")).isTrue();
        assertThat(DataScopeEvaluator.allows(scope, 7L, "0", "0")).isFalse();
    }

    @Tag("AC-ROLE-02-11")
    @Test
    void mergeCustomAndDeptChildrenUnionsDedupesSorted() {
        Map<Long, List<Long>> custom = new LinkedHashMap<>();
        custom.put(1L, List.of(30L, 20L, 25L));
        EffectiveDataScope scope = DataScopeEvaluator.merge(
                List.of(role(1L, DataScopeType.CUSTOM, false), role(2L, DataScopeType.DEPT_AND_CHILDREN, false)),
                10L,
                deptId -> List.of(10L, 11L, 12L),
                custom);

        assertThat(scope.all()).isFalse();
        assertThat(scope.includeSelf()).isFalse();
        assertThat(scope.deptIds()).containsExactly(10L, 11L, 12L, 20L, 25L, 30L);
    }

    @Tag("AC-ROLE-02-12")
    @Test
    void mergeDisabledRolesYieldsEmptyScope() {
        Role disabled = new Role(
                1L, "停用角色", "DISABLED_ROLE", RoleEnableStatus.DISABLED, DataScopeType.DEPT,
                "", false, 0, NOW);
        EffectiveDataScope scope = DataScopeEvaluator.merge(
                List.of(disabled), 10L, deptId -> List.of(deptId), Map.of());

        assertThat(scope).isEqualTo(EffectiveDataScope.empty());
        assertThat(scope.all()).isFalse();
        assertThat(scope.includeSelf()).isFalse();
        assertThat(scope.deptIds()).isEmpty();
        assertThat(DataScopeEvaluator.allows(scope, 7L, "10", "7")).isFalse();
    }

    @Tag("AC-ROLE-02-14")
    @Test
    void allowsSelfOnlyCurrentUserAndRejectsSameDeptPeer() {
        EffectiveDataScope scope = DataScopeEvaluator.merge(
                List.of(role(1L, DataScopeType.SELF, false)),
                10L,
                deptId -> List.of(deptId),
                Map.of());

        assertThat(scope.includeSelf()).isTrue();
        assertThat(scope.deptIds()).isEmpty();
        assertThat(DataScopeEvaluator.allows(scope, 7L, "0", "7")).isTrue();
        assertThat(DataScopeEvaluator.allows(scope, 7L, "10", "8")).isFalse();
        assertThat(DataScopeEvaluator.allows(scope, 7L, "0", "8")).isFalse();
    }

    @Tag("AC-ROLE-02-13")
    @Test
    void allowsDeptMembershipAndRejectsZeroDept() {
        EffectiveDataScope scope = new EffectiveDataScope(false, false, List.of(20L, 30L));

        assertThat(DataScopeEvaluator.allows(scope, 7L, "20", "0")).isTrue();
        assertThat(DataScopeEvaluator.allows(scope, 7L, "40", "0")).isFalse();
        assertThat(DataScopeEvaluator.allows(scope, 7L, "0", "7")).isFalse();
        assertThat(DataScopeEvaluator.allows(scope, 7L, "0", "0")).isFalse();
    }

    @Tag("AC-ROLE-02-19")
    @Test
    void mergeCustomContainingOwnDeptConvergesSelfToDeptScope() {
        EffectiveDataScope scope = DataScopeEvaluator.merge(
                List.of(role(1L, DataScopeType.CUSTOM, false), role(2L, DataScopeType.SELF, false)),
                10L,
                deptId -> List.of(deptId),
                Map.of(1L, List.of(10L, 40L)));

        assertThat(scope.all()).isFalse();
        assertThat(scope.includeSelf()).isFalse();
        assertThat(scope.deptIds()).containsExactly(10L, 40L);
    }

    @Tag("AC-ROLE-02-10")
    @Test
    void mergeBuiltinRoleYieldsAllScopeRegardlessOfStoredDataScopeType() {
        EffectiveDataScope scope = DataScopeEvaluator.merge(
                List.of(role(1L, DataScopeType.SELF, true)),
                10L,
                deptId -> List.of(deptId),
                Map.of());

        assertThat(scope.all()).isTrue();
        assertThat(scope.includeSelf()).isTrue();
        assertThat(scope.deptIds()).isEmpty();
    }

    @Tag("AC-ROLE-02-12")
    @Test
    void mergeNoEnabledRolesYieldsEmptyScope() {
        EffectiveDataScope scope = DataScopeEvaluator.merge(
                List.of(), 10L, deptId -> List.of(deptId), Map.of());

        assertThat(scope).isEqualTo(EffectiveDataScope.empty());
        assertThat(DataScopeEvaluator.allows(scope, 7L, "10", "7")).isFalse();
    }

    @Tag("AC-ROLE-02-13")
    @Test
    void mergeDeptChildrenCallsSubtreeProviderForUserDeptOnly() {
        Map<Long, List<Long>> requested = new LinkedHashMap<>();
        LongFunction<List<Long>> provider = deptId -> {
            requested.put(deptId, List.of(10L, 11L));
            return requested.get(deptId);
        };

        EffectiveDataScope scope = DataScopeEvaluator.merge(
                List.of(role(1L, DataScopeType.DEPT_AND_CHILDREN, false), role(2L, DataScopeType.CUSTOM, false)),
                10L,
                provider,
                Map.of(2L, List.of(50L)));

        assertThat(requested).containsOnlyKeys(10L);
        assertThat(scope.deptIds()).containsExactly(10L, 11L, 50L);
    }

    @Tag("AC-ROLE-02-19")
    @Test
    void effectiveDataScopeNormalizesNullDuplicateAndNonPositiveDeptIds() {
        EffectiveDataScope scope = new EffectiveDataScope(false, true, null);
        assertThat(scope.deptIds()).isEmpty();

        EffectiveDataScope normalized = new EffectiveDataScope(false, false, List.of(20L, 0L, -1L, 20L, 10L));
        assertThat(normalized.deptIds()).containsExactly(10L, 20L);
    }

    @Tag("AC-ROLE-02-12")
    @Test
    void mergeNullRolesOrNullSubtreeProviderFollowsDefaultDenyAndEmptyDeptSet() {
        assertThat(DataScopeEvaluator.merge(null, 10L, deptId -> List.of(deptId), Map.of()))
                .isEqualTo(EffectiveDataScope.empty());

        EffectiveDataScope scope = DataScopeEvaluator.merge(
                List.of(role(1L, DataScopeType.DEPT_AND_CHILDREN, false)),
                10L,
                null,
                Map.of());
        assertThat(scope.all()).isFalse();
        assertThat(scope.includeSelf()).isFalse();
        assertThat(scope.deptIds()).isEmpty();

        assertThat(DataScopeEvaluator.allows(null, 7L, "10", "7")).isFalse();
        assertThat(DataScopeEvaluator.allows(EffectiveDataScope.empty(), 7L, null, null)).isFalse();
    }

    private Role role(long id, DataScopeType type, boolean builtin) {
        return new Role(
                id, "角色" + id, "ROLE_" + id, RoleEnableStatus.ENABLED, type,
                "", builtin, 0, NOW);
    }
}
