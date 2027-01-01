package com.riccon.rbac.role;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.PreparedStatement;
import java.sql.Statement;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.support.GeneratedKeyHolder;

/**
 * 角色相关数据库约束集成测试：验证 role_info/role_menu/role_data_scope_dept 唯一索引与逻辑删除重建口径。
 */
class RoleDatabaseConstraintIT extends AbstractRoleIntegrationTest {

    @Test
    @Tag("AC-ROLE-01-15")
    void roleNameAndCodeUniqueWithinActiveRecords() {
        seedRole("唯一审计", "UNIQUE_CODE", 1, 4, 0);

        assertThatThrownBy(() -> seedRole("唯一审计", "UNIQUE_CODE_2", 1, 4, 0))
                .isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> seedRole("唯一审计2", "UNIQUE_CODE", 1, 4, 0))
                .isInstanceOf(DataAccessException.class);
    }

    @Test
    @Tag("AC-ROLE-01-14")
    void logicalDeleteReleasesUniqueKeysForRecreate() {
        long roleId = seedRole("可重建角色", "REBUILD_ROLE", 1, 4, 0);
        jdbcTemplate.update(
                "UPDATE role_info SET is_deleted = 1, delete_token = id, version = version + 1 WHERE id = ?",
                roleId);

        long recreated = seedRole("可重建角色", "REBUILD_ROLE", 1, 4, 0);

        assertThat(recreated).isNotEqualTo(roleId);
        Integer active = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM role_info WHERE role_code = ? AND is_deleted = 0",
                Integer.class, "REBUILD_ROLE");
        assertThat(active).isEqualTo(1);
    }

    @Test
    @Tag("AC-ROLE-01-02")
    void roleMenuAndDataScopeUniqueConstraintsSupportLogicalDeleteRebuild() {
        long roleId = seedRole("约束角色", "CONSTRAINT_ROLE", 1, 4, 0);
        long menuId = seedMenuRow(0L, "约束菜单", 2, "sys:constraint:menu", 1);
        long deptId = seedDeptRow(1L, "约束部门");
        assignRoleMenu(roleId, menuId);
        jdbcTemplate.update(
                "INSERT INTO role_data_scope_dept (role_id, dept_id) VALUES (?, ?)", roleId, deptId);

        assertThatThrownBy(() -> assignRoleMenu(roleId, menuId))
                .isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> jdbcTemplate.update(
                "INSERT INTO role_data_scope_dept (role_id, dept_id) VALUES (?, ?)", roleId, deptId))
                .isInstanceOf(DataAccessException.class);

        jdbcTemplate.update(
                "UPDATE role_menu SET is_deleted = 1, delete_token = id WHERE role_id = ? AND menu_id = ?",
                roleId, menuId);
        jdbcTemplate.update(
                "UPDATE role_data_scope_dept SET is_deleted = 1, delete_token = id "
                        + "WHERE role_id = ? AND dept_id = ?",
                roleId, deptId);
        assignRoleMenu(roleId, menuId);
        jdbcTemplate.update(
                "INSERT INTO role_data_scope_dept (role_id, dept_id) VALUES (?, ?)", roleId, deptId);

        assertThat(roleMenuIds(roleId)).containsExactly(menuId);
        assertThat(roleDeptIds(roleId)).containsExactly(deptId);
    }

    @Test
    @Tag("AC-ROLE-01-01")
    void baselineIndexesExistForRoleTables() {
        Integer indexes = jdbcTemplate.queryForObject(
                "SELECT COUNT(DISTINCT index_name) FROM information_schema.statistics "
                        + "WHERE table_schema = DATABASE() AND table_name IN "
                        + "('role_info', 'role_menu', 'role_data_scope_dept') AND index_name IN "
                        + "('uk_role_info_role_name_delete_token', 'uk_role_info_role_code_delete_token', "
                        + "'idx_role_info_create_time_id', "
                        + "'uk_role_menu_role_id_menu_id_delete_token', "
                        + "'uk_role_data_scope_dept_role_id_dept_id_delete_token')",
                Integer.class);
        assertThat(indexes).isEqualTo(5);
    }

    private long insertRoleForDuplicateCheck(String name, String code) {
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO role_info (role_name, role_code, enable_status, data_scope_type, is_builtin) "
                            + "VALUES (?, ?, 1, 4, 0)",
                    Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, name);
            statement.setString(2, code);
            return statement;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }
}
