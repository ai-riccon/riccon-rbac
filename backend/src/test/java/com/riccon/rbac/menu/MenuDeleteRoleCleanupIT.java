package com.riccon.rbac.menu;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import tools.jackson.databind.JsonNode;

/**
 * 菜单删除角色授权联动清理集成测试：覆盖 AC-MENU-01-10 的受影响角色版本递增、
 * 角色授权逻辑删除、关联用户权限实时失效、子节点拒绝保留、幂等重放与失败回滚。
 */
class MenuDeleteRoleCleanupIT extends AbstractMenuIntegrationTest {

    static void assertDeleteButtonRemovesRoleAssignmentsAndAudits(MenuApiIT test) {
        long dirId = test.insertMenuRow(0L, "清理目录", 1, null, 1, 1, test.currentTime());
        long menuId = test.insertMenuRow(dirId, "清理菜单", 2, "sys:cleanup:menu", 1, 1, test.currentTime());
        long buttonId = test.insertMenuRow(menuId, "清理按钮", 3, "sys:menu:list", 1, 1, test.currentTime());
        long keepMenuId = test.insertMenuRow(dirId, "保留菜单", 2, "sys:keep:menu", 2, 1, test.currentTime());
        long roleA = test.seedRole("CLEANUP_ROLE_A", 0);
        long roleB = test.seedRole("CLEANUP_ROLE_B", 0);
        long otherRole = test.seedRole("CLEANUP_ROLE_OTHER", 0);
        test.updateRow("INSERT INTO role_menu (role_id, menu_id) VALUES (?, ?)", roleA, buttonId);
        test.updateRow("INSERT INTO role_menu (role_id, menu_id) VALUES (?, ?)", roleA, keepMenuId);
        test.updateRow("INSERT INTO role_menu (role_id, menu_id) VALUES (?, ?)", roleB, buttonId);
        String userA = test.loginWithRole("cleanup_user_a", roleA);
        String userB = test.loginWithRole("cleanup_user_b", roleB);
        String admin = test.loginAsBuiltin("cleanup_admin");
        assertThat(test.getMenus(userA).status()).isEqualTo(200);
        assertThat(test.getMenus(userB).status()).isEqualTo(200);

        HttpResult result = test.deleteMenu(admin, String.valueOf(buttonId), "0", "IDEM-MENU-015");

        assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().path("code").asInt()).isZero();
        assertThat(result.body().path("message").asText()).isEqualTo("success");
        assertThat(result.body().path("data").path("affectedRoleCount").asInt()).isEqualTo(2);
        test.assertApiError(test.getMenus(userA), 403, 100003, "无操作权限");
        test.assertApiError(test.getMenus(userB), 403, 100003, "无操作权限");
        JsonNode menus = test.getMenus(admin).body().path("data").path("menus");
        assertThat(test.findNode(menus, String.valueOf(buttonId))).isNull();
        assertThat(test.findNode(menus, String.valueOf(menuId))).isNotNull();
        assertThat(test.findNode(menus, String.valueOf(keepMenuId))).isNotNull();
        Map<String, Object> deletedNode = test.queryRow(
                "SELECT is_deleted, delete_token, version FROM menu_node WHERE id = ?", buttonId);
        assertThat(((Number) deletedNode.get("is_deleted")).intValue()).isEqualTo(1);
        assertThat(((Number) deletedNode.get("delete_token")).longValue()).isEqualTo(buttonId);
        assertThat(((Number) deletedNode.get("version")).intValue()).isEqualTo(1);
        List<Map<String, Object>> links = test.queryRows(
                "SELECT id, role_id, is_deleted, delete_token, version FROM role_menu "
                        + "WHERE menu_id = ? ORDER BY role_id",
                buttonId);
        assertThat(links).hasSize(2);
        assertThat(links).extracting(row -> ((Number) row.get("role_id")).longValue()).containsExactly(roleA, roleB);
        for (Map<String, Object> row : links) {
            assertThat(((Number) row.get("is_deleted")).intValue()).isEqualTo(1);
            assertThat(((Number) row.get("delete_token")).longValue())
                    .isEqualTo(((Number) row.get("id")).longValue());
            assertThat(((Number) row.get("version")).intValue()).isEqualTo(1);
        }
        Map<String, Object> keepLink = test.queryRow(
                "SELECT is_deleted, version FROM role_menu WHERE role_id = ? AND menu_id = ?", roleA, keepMenuId);
        assertThat(((Number) keepLink.get("is_deleted")).intValue()).isZero();
        assertThat(((Number) keepLink.get("version")).intValue()).isZero();
        assertThat(roleVersion(test, roleA)).isEqualTo(1);
        assertThat(roleVersion(test, roleB)).isEqualTo(1);
        assertThat(roleVersion(test, otherRole)).isZero();
        List<Map<String, Object>> logs = test.operationLogs(buttonId, OP_DELETE);
        assertThat(logs).hasSize(1);
        Map<String, Object> log = logs.get(0);
        assertThat(log.get("result_status")).isEqualTo(RESULT_SUCCESS);
        assertThat(log.get("module_type")).isEqualTo(MODULE_MENU);
        assertThat(log.get("target_type")).isEqualTo(TARGET_MENU);
        assertThat(String.valueOf(log.get("target_name"))).isEqualTo("清理按钮");
        assertThat(String.valueOf(log.get("change_before"))).contains("清理按钮", "sys:menu:list");
        assertThat(String.valueOf(log.get("change_after")))
                .contains("\"affectedRoleCount\":2", "\"isDeleted\":true", "\"deleteToken\":\"" + buttonId + "\"");
    }

    @Test
    @Tag("AC-MENU-01-10")
    void deleteNodeWithChildrenRejectedKeepsRoleAssignmentsAndVersions() {
        long dirId = insertMenuRow(0L, "含子节点目录", 1, null, 1, 1, nowLocal());
        long childId = insertMenuRow(dirId, "下级按钮", 3, "sys:child:btn", 1, 1, nowLocal());
        long roleId = seedRole("CHILD_ROLE", 0);
        updateRow("INSERT INTO role_menu (role_id, menu_id) VALUES (?, ?)", roleId, childId);
        String token = loginAsBuiltin("menu_cleanup_children_admin");

        HttpResult result = deleteMenu(token, String.valueOf(dirId), "0", "IDEM-MENU-015-CHILD");

        assertApiError(result, 409, 140010, "存在子节点，不可删除");
        assertThat(asInt(queryRow("SELECT is_deleted FROM menu_node WHERE id = ?", dirId), "is_deleted")).isZero();
        assertThat(asInt(queryRow("SELECT is_deleted FROM role_menu WHERE role_id = ? AND menu_id = ?", roleId, childId),
                "is_deleted")).isZero();
        assertThat(roleVersion(this, roleId)).isZero();
        assertThat(operationLogs(dirId, OP_DELETE).stream()
                .filter(row -> Integer.valueOf(RESULT_SUCCESS).equals(row.get("result_status"))).count()).isZero();
    }

    @Test
    @Tag("AC-MENU-01-10")
    void deleteButtonReplayDoesNotCleanupOrIncrementRoleVersionTwice() {
        long menuId = insertMenuRow(0L, "幂等菜单", 2, "sys:replay:menu", 1, 1, nowLocal());
        long buttonId = insertMenuRow(menuId, "幂等按钮", 3, "sys:replay:btn", 1, 1, nowLocal());
        long roleId = seedRole("REPLAY_ROLE", 0);
        updateRow("INSERT INTO role_menu (role_id, menu_id) VALUES (?, ?)", roleId, buttonId);
        String token = loginAsBuiltin("menu_cleanup_replay_admin");
        String key = "IDEM-MENU-015-REPLAY";

        HttpResult first = deleteMenu(token, String.valueOf(buttonId), "0", key);
        HttpResult replay = deleteMenu(token, String.valueOf(buttonId), "0", key);

        assertThat(first.status()).isEqualTo(200);
        assertThat(first.body().path("data").path("affectedRoleCount").asInt()).isEqualTo(1);
        assertSameResult(replay, first);
        assertThat(header(replay, "Idempotent-Replay")).isEqualTo("true");
        assertThat(roleVersion(this, roleId)).isEqualTo(1);
        assertThat(asInt(queryRow("SELECT version FROM role_menu WHERE role_id = ? AND menu_id = ?", roleId, buttonId),
                "version")).isEqualTo(1);
        assertThat(operationLogs(buttonId, OP_DELETE)).hasSize(1);
    }

    @Test
    @Tag("AC-MENU-01-10")
    void deleteButtonWithoutPermissionLeavesAssignmentsAndRoleVersionsUnchanged() {
        long menuId = insertMenuRow(0L, "无权菜单", 2, "sys:forbid:menu", 1, 1, nowLocal());
        long buttonId = insertMenuRow(menuId, "无权按钮", 3, "sys:forbid:btn", 1, 1, nowLocal());
        long roleId = seedRole("FORBID_ROLE", 0);
        updateRow("INSERT INTO role_menu (role_id, menu_id) VALUES (?, ?)", roleId, buttonId);
        String token = loginWithoutPermissions("menu_cleanup_no_perm");

        HttpResult result = deleteMenu(token, String.valueOf(buttonId), "0", "IDEM-MENU-015-FORBID");

        assertApiError(result, 403, 100003, "无操作权限");
        assertThat(asInt(queryRow("SELECT is_deleted FROM menu_node WHERE id = ?", buttonId), "is_deleted")).isZero();
        assertThat(asInt(queryRow("SELECT is_deleted FROM role_menu WHERE role_id = ? AND menu_id = ?", roleId, buttonId),
                "is_deleted")).isZero();
        assertThat(roleVersion(this, roleId)).isZero();
    }

    @Test
    @Tag("AC-MENU-01-10")
    void deleteButtonFailureRollsBackMenuDeletionAndRoleAssignments() {
        long menuId = insertMenuRow(0L, "回滚菜单", 2, "sys:rollback:menu", 1, 1, nowLocal());
        long buttonId = insertMenuRow(menuId, "回滚按钮", 3, "sys:rollback:btn", 1, 1, nowLocal());
        long roleId = seedRole("ROLLBACK_ROLE", 0);
        updateRow("UPDATE role_info SET version = 4294967295 WHERE id = ?", roleId);
        updateRow("INSERT INTO role_menu (role_id, menu_id) VALUES (?, ?)", roleId, buttonId);
        String token = loginAsBuiltin("menu_cleanup_rollback_admin");

        HttpResult result = deleteMenu(token, String.valueOf(buttonId), "0", "IDEM-MENU-015-ROLLBACK");

        assertApiError(result, 500, 100500, "系统内部错误");
        Map<String, Object> nodeRow = queryRow("SELECT is_deleted, version FROM menu_node WHERE id = ?", buttonId);
        assertThat(asInt(nodeRow, "is_deleted")).isZero();
        assertThat(asInt(nodeRow, "version")).isZero();
        Map<String, Object> linkRow = queryRow(
                "SELECT is_deleted, version FROM role_menu WHERE role_id = ? AND menu_id = ?", roleId, buttonId);
        assertThat(asInt(linkRow, "is_deleted")).isZero();
        assertThat(asInt(linkRow, "version")).isZero();
        assertThat(roleVersion(this, roleId)).isEqualTo(4294967295L);
        List<Map<String, Object>> logs = operationLogs(buttonId, OP_DELETE);
        assertThat(logs).hasSize(1);
        assertThat(logs.get(0).get("result_status")).isEqualTo(RESULT_FAILURE);
    }

    private static long roleVersion(AbstractMenuIntegrationTest test, long roleId) {
        return asLong(test.queryRow("SELECT version FROM role_info WHERE id = ?", roleId), "version");
    }

    private static int asInt(Map<String, Object> row, String column) {
        return ((Number) row.get(column)).intValue();
    }

    private static long asLong(Map<String, Object> row, String column) {
        return ((Number) row.get(column)).longValue();
    }
}
