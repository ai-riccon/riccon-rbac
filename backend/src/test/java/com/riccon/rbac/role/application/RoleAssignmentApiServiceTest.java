package com.riccon.rbac.role.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.riccon.rbac.role.api.BuiltinRoleInfo;
import com.riccon.rbac.role.api.RoleAssignmentInfo;
import com.riccon.rbac.role.domain.DataScopeType;
import com.riccon.rbac.role.domain.Role;
import com.riccon.rbac.role.domain.RoleEnableStatus;
import com.riccon.rbac.role.domain.RoleRepository;

class RoleAssignmentApiServiceTest {

    private RoleRepository roleRepository;
    private RoleAssignmentApiService service;

    @BeforeEach
    void setUp() {
        roleRepository = mock(RoleRepository.class);
        Clock clock = Clock.fixed(Instant.parse("2027-01-01T02:00:00Z"), ZoneId.of("Asia/Shanghai"));
        service = new RoleAssignmentApiService(roleRepository, clock);
    }

    @Test
    void findActiveRolesReturnsOnlyFoundRolesAndHandlesEmpty() {
        Role enabled = role(1L, "审核员", "AUDITOR", RoleEnableStatus.ENABLED, DataScopeType.SELF, false, "");
        when(roleRepository.findActiveByIds(List.of(1L, 2L))).thenReturn(List.of(enabled));
        Map<Long, RoleAssignmentInfo> result = service.findActiveRoles(List.of(1L, 2L, 1L));
        assertThat(result).containsOnlyKeys(1L);
        assertThat(result.get(1L).roleName()).isEqualTo("审核员");
        assertThat(result.get(1L).enableStatus()).isEqualTo("ENABLED");
        assertThat(result.get(1L).builtin()).isFalse();
        assertThat(service.findActiveRoles(null)).isEmpty();
        assertThat(service.findActiveRoles(List.of())).isEmpty();
    }

    @Test
    void ensureBuiltinRoleReturnsExistingValidRoleWithoutWriting() {
        Role builtin = builtin(9L, "超级管理员", "SUPER_ADMIN", RoleEnableStatus.ENABLED,
                DataScopeType.ALL, "", 2);
        when(roleRepository.findActivePage(null, null, null, 0, 1000)).thenReturn(List.of(builtin));
        BuiltinRoleInfo info = service.ensureBuiltinRole();
        assertThat(info.roleId()).isEqualTo(9L);
        assertThat(info.created()).isFalse();
        assertThat(info.roleName()).isEqualTo("超级管理员");
        verify(roleRepository, never()).insert(any());
    }

    @Test
    void ensureBuiltinRoleCreatesConfiguredRoleWhenAbsent() {
        when(roleRepository.findActivePage(null, null, null, 0, 1000)).thenReturn(List.of());
        when(roleRepository.existsActiveByName("超级管理员", null)).thenReturn(false);
        when(roleRepository.existsActiveByCode("SUPER_ADMIN", null)).thenReturn(false);
        when(roleRepository.insert(any(Role.class))).thenReturn(21L);
        BuiltinRoleInfo info = service.ensureBuiltinRole();
        assertThat(info.roleId()).isEqualTo(21L);
        assertThat(info.created()).isTrue();
        assertThat(info.version()).isZero();
        verify(roleRepository).insert(org.mockito.ArgumentMatchers.argThat(role ->
                role.builtin()
                        && role.roleName().equals("超级管理员")
                        && role.roleCode().equals("SUPER_ADMIN")
                        && role.enableStatus() == RoleEnableStatus.ENABLED
                        && role.dataScopeType() == DataScopeType.ALL
                        && role.remark().isEmpty()));
    }

    @Test
    void ensureBuiltinRoleFailsClosedOnMismatchMultipleOrOccupation() {
        when(roleRepository.findActivePage(null, null, null, 0, 1000)).thenReturn(List.of(
                builtin(1L, "内置管理员", "SUPER_ADMIN", RoleEnableStatus.ENABLED, DataScopeType.ALL, "", 0)));
        assertThatThrownBy(() -> service.ensureBuiltinRole()).isInstanceOf(IllegalStateException.class);

        when(roleRepository.findActivePage(null, null, null, 0, 1000)).thenReturn(List.of(
                builtin(1L, "超级管理员", "SUPER_ADMIN", RoleEnableStatus.ENABLED, DataScopeType.ALL, "", 0),
                builtin(2L, "超级管理员", "SUPER_ADMIN", RoleEnableStatus.ENABLED, DataScopeType.ALL, "", 0)));
        assertThatThrownBy(() -> service.ensureBuiltinRole()).isInstanceOf(IllegalStateException.class);

        when(roleRepository.findActivePage(null, null, null, 0, 1000)).thenReturn(List.of());
        when(roleRepository.existsActiveByName("超级管理员", null)).thenReturn(true);
        assertThatThrownBy(() -> service.ensureBuiltinRole()).isInstanceOf(IllegalStateException.class);
        verify(roleRepository, never()).insert(any());
    }

    @Test
    void ensureBuiltinRoleRejectsDeleteTokenLikeRoleNameOrCodeConflict() {
        when(roleRepository.findActivePage(null, null, null, 0, 1000)).thenReturn(List.of());
        when(roleRepository.existsActiveByName("超级管理员", null)).thenReturn(false);
        when(roleRepository.existsActiveByCode("SUPER_ADMIN", null)).thenReturn(true);
        assertThatThrownBy(() -> service.ensureBuiltinRole()).isInstanceOf(IllegalStateException.class);
        verify(roleRepository, never()).insert(any());
    }

    private Role role(long id, String name, String code, RoleEnableStatus status, DataScopeType scope,
            boolean builtin, String remark) {
        return new Role(id, name, code, status, scope, remark, builtin, 0,
                LocalDateTime.of(2027, 1, 1, 10, 0));
    }

    private Role builtin(long id, String name, String code, RoleEnableStatus status, DataScopeType scope,
            String remark, int version) {
        return new Role(id, name, code, status, scope, remark, true, version,
                LocalDateTime.of(2027, 1, 1, 10, 0));
    }
}
