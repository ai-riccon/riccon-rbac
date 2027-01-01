package com.riccon.rbac.role.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * 角色领域枚举与规则单元测试，覆盖 130001 至 130014 领域规则与内置角色保护。
 */
class RolePolicyTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2027, 1, 1, 10, 0);

    @Test
    @Tag("AC-ROLE-01-03")
    void requireRoleNameAndCodeRejectBlank() {
        assertRule(() -> RolePolicy.requireRoleName(" "), RoleError.ROLE_NAME_REQUIRED);
        assertRule(() -> RolePolicy.requireRoleName(null), RoleError.ROLE_NAME_REQUIRED);
        assertRule(() -> RolePolicy.requireRoleCode(""), RoleError.ROLE_CODE_REQUIRED);
        assertRule(() -> RolePolicy.requireRoleCode(null), RoleError.ROLE_CODE_REQUIRED);
        assertThatCode(() -> RolePolicy.requireRoleName("审计管理员")).doesNotThrowAnyException();
        assertThatCode(() -> RolePolicy.requireRoleCode("AUDITOR")).doesNotThrowAnyException();
    }

    @Test
    @Tag("AC-ROLE-01-05")
    void builtinRoleCannotEditDisableDeleteOrChangePermissions() {
        Role builtin = role("内置管理员", "SUPER_ADMIN", RoleEnableStatus.ENABLED, DataScopeType.ALL, true, 0);
        assertRule(() -> RolePolicy.validateEditable(builtin), RoleError.BUILTIN_ROLE_IMMUTABLE);
        assertRule(() -> RolePolicy.validateStatusChange(builtin, RoleEnableStatus.DISABLED),
                RoleError.BUILTIN_ROLE_CANNOT_DISABLE);
        assertRule(() -> RolePolicy.validateDelete(builtin, false), RoleError.BUILTIN_ROLE_CANNOT_DELETE);
        assertRule(() -> RolePolicy.validateMenuAssignment(builtin),
                RoleError.BUILTIN_ROLE_PERMISSION_IMMUTABLE);
        assertRule(() -> RolePolicy.validateDataScopeUpdate(builtin), RoleError.BUILTIN_ROLE_IMMUTABLE);

        Role normal = role("运营", "OPERATOR", RoleEnableStatus.ENABLED, DataScopeType.SELF, false, 0);
        assertThatCode(() -> RolePolicy.validateEditable(normal)).doesNotThrowAnyException();
        assertThatCode(() -> RolePolicy.validateStatusChange(normal, RoleEnableStatus.DISABLED))
                .doesNotThrowAnyException();
        assertThatCode(() -> RolePolicy.validateMenuAssignment(normal)).doesNotThrowAnyException();
        assertThatCode(() -> RolePolicy.validateDataScopeUpdate(normal)).doesNotThrowAnyException();
        assertRule(() -> RolePolicy.validateDelete(normal, true), RoleError.ROLE_HAS_USERS);
        assertThatCode(() -> RolePolicy.validateDelete(normal, false)).doesNotThrowAnyException();
    }

    @Test
    @Tag("AC-ROLE-01-05")
    void roleCodeImmutableOnlyWhenDifferent() {
        Role role = role("运营", "OPERATOR", RoleEnableStatus.ENABLED, DataScopeType.SELF, false, 2);
        assertThatCode(() -> RolePolicy.validateRoleCodeUnchanged(role, null)).doesNotThrowAnyException();
        assertThatCode(() -> RolePolicy.validateRoleCodeUnchanged(role, "OPERATOR")).doesNotThrowAnyException();
        assertRule(() -> RolePolicy.validateRoleCodeUnchanged(role, "OPERATOR_NEW"), RoleError.ROLE_CODE_IMMUTABLE);
    }

    @Test
    @Tag("AC-ROLE-01-08")
    void assignableMenusMustBeSubsetOfEffectiveMenuOrButtonIds() {
        assertThatCode(() -> RolePolicy.validateAssignableMenus(List.of(1L, 2L), Set.of(1L, 2L, 3L)))
                .doesNotThrowAnyException();
        assertRule(() -> RolePolicy.validateAssignableMenus(List.of(1L, 9L), Set.of(1L, 2L)),
                RoleError.INVALID_PERMISSION_ITEM);
        assertRule(() -> RolePolicy.validateAssignableMenus(List.of(1L), Set.of()),
                RoleError.INVALID_PERMISSION_ITEM);
    }

    @Test
    @Tag("AC-ROLE-01-11")
    void customDataScopeRequiresAtLeastOneDept() {
        assertRule(() -> RolePolicy.validateCustomDeptIds(DataScopeType.CUSTOM, List.of()),
                RoleError.CUSTOM_DEPT_REQUIRED);
        assertThatCode(() -> RolePolicy.validateCustomDeptIds(DataScopeType.CUSTOM, List.of(1L)))
                .doesNotThrowAnyException();
        assertThatCode(() -> RolePolicy.validateCustomDeptIds(DataScopeType.SELF, List.of()))
                .doesNotThrowAnyException();
    }

    @Test
    @Tag("AC-ROLE-01-01")
    void enumsMapDatabaseCodesAndLabels() {
        assertThat(RoleEnableStatus.fromCode(1)).isEqualTo(RoleEnableStatus.ENABLED);
        assertThat(RoleEnableStatus.fromCode(2)).isEqualTo(RoleEnableStatus.DISABLED);
        assertThat(RoleEnableStatus.ENABLED.label()).isEqualTo("ENABLED");
        assertThat(RoleEnableStatus.parseLabel("DISABLED")).contains(RoleEnableStatus.DISABLED);
        assertThat(RoleEnableStatus.parseLabel("UNKNOWN")).isEmpty();
        assertThat(DataScopeType.fromCode(1)).isEqualTo(DataScopeType.ALL);
        assertThat(DataScopeType.fromCode(2)).isEqualTo(DataScopeType.DEPT_AND_CHILDREN);
        assertThat(DataScopeType.fromCode(3)).isEqualTo(DataScopeType.DEPT);
        assertThat(DataScopeType.fromCode(4)).isEqualTo(DataScopeType.SELF);
        assertThat(DataScopeType.fromCode(5)).isEqualTo(DataScopeType.CUSTOM);
        assertThat(DataScopeType.parseLabel("CUSTOM")).contains(DataScopeType.CUSTOM);
        assertThat(DataScopeType.parseLabel("GLOBAL")).isEmpty();
        assertThat(RoleError.ROLE_NAME_EXISTS.getCode()).isEqualTo(130001);
        assertThat(RoleError.ROLE_CODE_REQUIRED.getHttpStatus()).isEqualTo(400);
        assertThat(RoleError.ROLE_HAS_USERS.getMessage()).isEqualTo("角色存在关联用户，不可删除");
    }

    private Role role(
            String name, String code, RoleEnableStatus status, DataScopeType scope, boolean builtin, int version) {
        return new Role(1L, name, code, status, scope, "说明", builtin, version, NOW);
    }

    private void assertRule(Runnable action, RoleError expected) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(RoleRuleException.class, exception -> {
                    assertThat(exception.getError()).isEqualTo(expected);
                    assertThat(exception.getMessage()).isEqualTo(expected.getMessage());
                });
    }
}
