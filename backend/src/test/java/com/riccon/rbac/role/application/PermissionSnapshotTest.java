package com.riccon.rbac.role.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.riccon.rbac.role.application.permission.PermissionSnapshot;

/**
 * 权限求值快照单元测试：启用/内置/权限集合/空快照放行边界。
 */
class PermissionSnapshotTest {

    @Tag("AC-ROLE-02-07")
    @Test
    void snapshotAllowsBuiltinAndGrantedPermissionOnlyForActiveUser() {
        PermissionSnapshot normal = new PermissionSnapshot(true, false, List.of("sys:user:list"), List.of());
        assertThat(normal.allows("sys:user:list")).isTrue();
        assertThat(normal.allows("sys:role:list")).isFalse();
        assertThat(normal.allows(null)).isFalse();

        PermissionSnapshot builtin = new PermissionSnapshot(true, true, List.of(), List.of());
        assertThat(builtin.allows("sys:any:permission")).isTrue();
        assertThat(builtin.allows(null)).isFalse();

        PermissionSnapshot inactive = PermissionSnapshot.inactive();
        assertThat(inactive.activeUser()).isFalse();
        assertThat(inactive.builtin()).isFalse();
        assertThat(inactive.permissionCodes()).isEmpty();
        assertThat(inactive.menuNodes()).isEmpty();
        assertThat(inactive.allows("sys:user:list")).isFalse();
    }
}
