package com.riccon.rbac.role;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.riccon.rbac.role.api.RoleMenuCleanupService;

/**
 * IF-ROLE-15 公开应用接口集成测试：清理指定菜单/按钮节点全部角色授权，
 * 对受影响角色去重递增 role_info.version 并返回受影响角色数。
 */
class RoleMenuCleanupServiceIT extends AbstractRoleIntegrationTest {

    @Autowired
    private RoleMenuCleanupService roleMenuCleanupService;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    @Tag("AC-MENU-01-10")
    void cleanupMenuRoleAssignmentsDeletesLinksAndIncrementsAffectedRolesOnce() {
        long buttonId = seedMenuRow(0L, "IF15按钮", 3, "sys:if15:btn", 1);
        long keepMenuId = seedMenuRow(0L, "保留菜单", 2, "sys:if15:keep", 1);
        long roleA = seedRole("IF15_ROLE_A", 0);
        long roleB = seedRole("IF15_ROLE_B", 0);
        long otherRole = seedRole("IF15_ROLE_OTHER", 0);
        assignRoleMenu(roleA, buttonId);
        assignRoleMenu(roleA, keepMenuId);
        assignRoleMenu(roleB, buttonId);

        int affected = roleMenuCleanupService.cleanupMenuRoleAssignments(buttonId);

        assertThat(affected).isEqualTo(2);
        List<Map<String, Object>> links = jdbcTemplate.queryForList(
                "SELECT id, role_id, is_deleted, delete_token, version FROM role_menu "
                        + "WHERE menu_id = ? ORDER BY role_id",
                buttonId);
        assertThat(links).hasSize(2);
        for (Map<String, Object> row : links) {
            assertThat(((Number) row.get("is_deleted")).intValue()).isEqualTo(1);
            assertThat(((Number) row.get("delete_token")).longValue())
                    .isEqualTo(((Number) row.get("id")).longValue());
            assertThat(((Number) row.get("version")).intValue()).isEqualTo(1);
        }
        assertThat(jdbcTemplate.queryForObject(
                "SELECT is_deleted FROM role_menu WHERE role_id = ? AND menu_id = ?", Integer.class, roleA, keepMenuId))
                .isZero();
        assertThat(roleVersion(roleA)).isEqualTo(1L);
        assertThat(roleVersion(roleB)).isEqualTo(1L);
        assertThat(roleVersion(otherRole)).isZero();

        int replay = roleMenuCleanupService.cleanupMenuRoleAssignments(buttonId);

        assertThat(replay).isZero();
        assertThat(roleVersion(roleA)).isEqualTo(1L);
        assertThat(roleVersion(roleB)).isEqualTo(1L);
    }

    @Test
    @Tag("AC-MENU-01-10")
    void cleanupMenuRoleAssignmentsWithoutLinksReturnsZeroAndKeepsRoleVersions() {
        long menuId = seedMenuRow(0L, "无授权菜单", 2, "sys:if15:none", 1);
        long roleId = seedRole("IF15_ROLE_NONE", 0);

        int affected = roleMenuCleanupService.cleanupMenuRoleAssignments(menuId);

        assertThat(affected).isZero();
        assertThat(roleVersion(roleId)).isZero();
    }

    @Test
    @Tag("AC-MENU-01-10")
    void cleanupMenuRoleAssignmentsWithNonPositiveMenuIdReturnsZero() {
        assertThat(roleMenuCleanupService.cleanupMenuRoleAssignments(0L)).isZero();
        assertThat(roleMenuCleanupService.cleanupMenuRoleAssignments(-1L)).isZero();
    }

    @Test
    @Tag("AC-MENU-01-10")
    void cleanupMenuRoleAssignmentsProcessesMoreThanOneBatch() {
        long menuId = seedMenuRow(0L, "批量边界按钮", 3, "sys:if15:batch", 1);
        int roleTotal = 501;
        List<Object[]> links = new ArrayList<>(roleTotal);
        long firstRole = 0L;
        long lastRole = 0L;
        for (int index = 0; index < roleTotal; index++) {
            long roleId = seedRole("IF15_BATCH_" + index, 0);
            if (index == 0) {
                firstRole = roleId;
            }
            if (index == roleTotal - 1) {
                lastRole = roleId;
            }
            links.add(new Object[] {roleId, menuId});
        }
        jdbcTemplate.batchUpdate("INSERT INTO role_menu (role_id, menu_id) VALUES (?, ?)", links);

        int affected = roleMenuCleanupService.cleanupMenuRoleAssignments(menuId);

        assertThat(affected).isEqualTo(roleTotal);
        assertThat(roleVersion(firstRole)).isEqualTo(1L);
        assertThat(roleVersion(lastRole)).isEqualTo(1L);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM role_info WHERE version = 1", Integer.class)).isEqualTo(roleTotal);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM role_menu WHERE menu_id = ? AND is_deleted = 1", Integer.class, menuId))
                .isEqualTo(roleTotal);
    }

    @Test
    @Tag("AC-MENU-01-10")
    void cleanupMenuRoleAssignmentsJoinsCallerTransactionAndRollsBack() {
        long menuId = seedMenuRow(0L, "事务回滚按钮", 3, "sys:if15:rollback", 1);
        long roleId = seedRole("IF15_ROLE_ROLLBACK", 0);
        assignRoleMenu(roleId, menuId);
        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);

        assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(status -> {
            roleMenuCleanupService.cleanupMenuRoleAssignments(menuId);
            throw new IllegalStateException("force rollback");
        })).isInstanceOf(IllegalStateException.class).hasMessage("force rollback");

        assertThat(jdbcTemplate.queryForObject(
                "SELECT is_deleted FROM role_menu WHERE role_id = ? AND menu_id = ?", Integer.class, roleId, menuId))
                .isZero();
        assertThat(roleVersion(roleId)).isZero();
    }

    private long roleVersion(long roleId) {
        Object value = jdbcTemplate.queryForMap("SELECT version FROM role_info WHERE id = ?", roleId).get("version");
        return ((Number) value).longValue();
    }
}
