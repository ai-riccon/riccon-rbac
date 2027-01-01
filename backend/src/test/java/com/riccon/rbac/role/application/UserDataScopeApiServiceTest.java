package com.riccon.rbac.role.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.riccon.rbac.dept.api.DeptQueryApi;
import com.riccon.rbac.role.api.EffectiveDataScopeInfo;
import com.riccon.rbac.role.domain.DataScopeType;
import com.riccon.rbac.role.domain.Role;
import com.riccon.rbac.role.domain.RoleEnableStatus;
import com.riccon.rbac.role.domain.RoleRepository;
import com.riccon.rbac.user.api.UserAccessInfo;
import com.riccon.rbac.user.api.UserQueryApi;

class UserDataScopeApiServiceTest {

    private UserQueryApi userQueryApi;
    private RoleRepository roleRepository;
    private DeptQueryApi deptQueryApi;
    private UserDataScopeApiService service;

    @BeforeEach
    void setUp() {
        userQueryApi = mock(UserQueryApi.class);
        roleRepository = mock(RoleRepository.class);
        deptQueryApi = mock(DeptQueryApi.class);
        service = new UserDataScopeApiService(userQueryApi, roleRepository, deptQueryApi);
    }

    @Test
    void disabledOrMissingUserReturnsEmptyScopeAndAllowsNothing() {
        when(userQueryApi.findAccessByUserId(1L)).thenReturn(Optional.empty());
        when(userQueryApi.findAccessByUserId(2L)).thenReturn(Optional.of(
                new UserAccessInfo(2L, "u2", "用户二", 10L, 2, Set.of(1L))));
        EffectiveDataScopeInfo missing = service.resolveDataScope(1L);
        assertThat(missing.all()).isFalse();
        assertThat(missing.includeSelf()).isFalse();
        assertThat(missing.deptIds()).isEmpty();
        assertThat(service.allows(1L, 10L, 2L)).isFalse();
        assertThat(service.allows(2L, 10L, 2L)).isFalse();
    }

    @Test
    void allScopeAndBuiltinOrAllRoleAllowsAnyTarget() {
        when(userQueryApi.findAccessByUserId(1L)).thenReturn(Optional.of(
                new UserAccessInfo(1L, "admin", "管理员", 1L, 1, Set.of(1L))));
        when(roleRepository.findActiveByIds(Set.of(1L))).thenReturn(List.of(
                new Role(1L, "超级管理员", "SUPER_ADMIN", RoleEnableStatus.ENABLED,
                        DataScopeType.ALL, "", true, 0, LocalDateTime.now())));
        assertThat(service.resolveDataScope(1L).all()).isTrue();
        assertThat(service.resolveDataScope(1L).includeSelf()).isTrue();
        assertThat(service.allows(1L, 999L, 888L)).isTrue();
    }

    @Test
    void deptScopeMergesChildrenAndCustomDeptsAndSelf() {
        when(userQueryApi.findAccessByUserId(3L)).thenReturn(Optional.of(
                new UserAccessInfo(3L, "u3", "用户三", 20L, 1, Set.of(2L, 3L, 4L))));
        Role deptRole = new Role(2L, "本部门及子部门", "D", RoleEnableStatus.ENABLED,
                DataScopeType.DEPT_AND_CHILDREN, "", false, 0, LocalDateTime.now());
        Role customRole = new Role(3L, "自定义", "C", RoleEnableStatus.ENABLED,
                DataScopeType.CUSTOM, "", false, 0, LocalDateTime.now());
        Role selfRole = new Role(4L, "仅本人", "S", RoleEnableStatus.ENABLED,
                DataScopeType.SELF, "", false, 0, LocalDateTime.now());
        when(roleRepository.findActiveByIds(Set.of(2L, 3L, 4L))).thenReturn(List.of(deptRole, customRole, selfRole));
        when(roleRepository.findCustomDeptIdsByRoleIds(List.of(3L))).thenReturn(Map.of(3L, List.of(30L, 31L)));
        when(deptQueryApi.listSelfAndDescendantIds(20L)).thenReturn(List.of(20L, 21L, 22L));
        EffectiveDataScopeInfo info = service.resolveDataScope(3L);
        assertThat(info.all()).isFalse();
        assertThat(info.includeSelf()).isFalse();
        assertThat(info.deptIds()).containsExactly(20L, 21L, 22L, 30L, 31L);
        assertThat(service.allows(3L, 20L, 99L)).isTrue();
        assertThat(service.allows(3L, 0L, 3L)).isFalse();
        assertThat(service.allows(3L, 0L, 0L)).isFalse();
        assertThat(service.allows(3L, 99L, 3L)).isFalse();
        assertThat(service.allows(3L, 99L, 100L)).isFalse();
    }

    @Test
    void noEnabledRoleReturnsEmptyScope() {
        when(userQueryApi.findAccessByUserId(5L)).thenReturn(Optional.of(
                new UserAccessInfo(5L, "u5", "用户五", 20L, 1, Set.of(6L))));
        when(roleRepository.findActiveByIds(Set.of(6L))).thenReturn(List.of());
        EffectiveDataScopeInfo info = service.resolveDataScope(5L);
        assertThat(info.all()).isFalse();
        assertThat(info.deptIds()).isEmpty();
        assertThat(service.allows(5L, 20L, 5L)).isFalse();
    }
}
