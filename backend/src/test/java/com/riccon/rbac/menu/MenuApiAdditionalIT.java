package com.riccon.rbac.menu;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.riccon.rbac.menu.api.MenuQueryApi;
import tools.jackson.databind.JsonNode;

/**
 * 菜单管理补充接口测试：删除无子节点基础分支与审计、额外状态权限校验、层级拒绝对话与 IF-MENU-06 状态计算。
 */
class MenuApiAdditionalIT extends AbstractMenuIntegrationTest {

    @Autowired
    private MenuQueryApi menuQueryApi;

    @Test
    @Tag("AC-MENU-01-09")
    void deleteLeafMenuLogicallyDeletesAndWritesBaseAudit() {
        long menuId = insertMenuRow(0L, "叶子菜单", 2, "sys:leaf:menu", 1, 1, nowLocal());
        String token = loginAsBuiltin("menu_delete_leaf_admin");

        HttpResult result = deleteMenu(token, String.valueOf(menuId), "0", "IDEM-ADD-DEL-001");

        assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().path("code").asInt()).isZero();
        assertThat(result.body().path("message").asText()).isEqualTo("success");
        assertThat(result.body().path("data").path("affectedRoleCount").asInt()).isZero();
        assertThat(getMenus(token).body().path("data").path("menus").size()).isZero();
        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT is_deleted, delete_token, version FROM menu_node WHERE id = ?", menuId);
        assertThat(((Number) row.get("is_deleted")).intValue()).isEqualTo(1);
        assertThat(((Number) row.get("delete_token")).longValue()).isEqualTo(menuId);
        assertThat(((Number) row.get("version")).intValue()).isEqualTo(1);
        List<Map<String, Object>> logs = operationLogs(menuId, OP_DELETE);
        assertThat(logs).hasSize(1);
        assertThat(logs.get(0).get("result_status")).isEqualTo(RESULT_SUCCESS);
        assertThat(logs.get(0).get("module_type")).isEqualTo(MODULE_MENU);
        assertThat(logs.get(0).get("target_type")).isEqualTo(TARGET_MENU);
        assertThat(String.valueOf(logs.get(0).get("target_name"))).isEqualTo("叶子菜单");
        assertThat(String.valueOf(logs.get(0).get("change_before"))).contains("叶子菜单", "sys:leaf:menu");
        assertThat(String.valueOf(logs.get(0).get("change_after")))
                .contains("\"isDeleted\":true", "\"deleteToken\":\"" + menuId + "\"");
    }

    @Test
    @Tag("AC-MENU-01-05")
    void updateWithStatusChangeRequiresExtraStatusPermission() {
        long menuId = insertMenuRow(0L, "目标菜单", 2, "sys:target:menu", 1, 1, nowLocal());
        String token = loginWithPermissions("menu_update_only", PERMISSION_UPDATE);

        HttpResult forbidden = updateMenu(
                token, String.valueOf(menuId), "0", "目标菜单改", "MENU", "sys:target:menu", 1,
                "DISABLED", 0, "IDEM-ADD-PERM-001");
        assertApiError(forbidden, 403, 100003, "无操作权限");
        Map<String, Object> unchanged = jdbcTemplate.queryForMap(
                "SELECT menu_name, enable_status, version FROM menu_node WHERE id = ?", menuId);
        assertThat(String.valueOf(unchanged.get("menu_name"))).isEqualTo("目标菜单");
        assertThat(((Number) unchanged.get("enable_status")).intValue()).isEqualTo(1);
        assertThat(((Number) unchanged.get("version")).intValue()).isZero();

        HttpResult allowed = updateMenu(
                token, String.valueOf(menuId), "0", "目标菜单改", "MENU", "sys:target:menu", 2,
                "ENABLED", 0, "IDEM-ADD-PERM-002");
        assertThat(allowed.status()).isEqualTo(200);
        assertThat(allowed.body().path("data").path("version").asInt()).isEqualTo(1);
    }

    @Test
    @Tag("AC-MENU-01-04")
    void hierarchyAndDirectoryPermissionCodeRulesRejected() {
        long dirId = insertMenuRow(0L, "目录", 1, null, 1, 1, nowLocal());
        long menuId = insertMenuRow(dirId, "菜单", 2, "sys:parent:menu", 1, 1, nowLocal());
        String token = loginAsBuiltin("menu_hierarchy_admin");

        assertApiError(createMenu(
                token, "0", "带标识目录", "DIRECTORY", "sys:bad:dir", 1, null, "IDEM-ADD-H-001"),
                400, 140012, "目录不得设置权限标识");
        assertApiError(createMenu(
                token, "999999", "缺上级菜单", "MENU", "sys:missing:parent", 1, null, "IDEM-ADD-H-002"),
                400, 140005, "上级节点不存在");
        assertApiError(createMenu(
                token, String.valueOf(menuId), "菜单下菜单", "MENU", "sys:menu:under:menu", 1, null, "IDEM-ADD-H-003"),
                400, 140007, "节点类型与上级层级不匹配");
        assertApiError(createMenu(
                token, String.valueOf(menuId), "菜单下目录", "DIRECTORY", null, 1, null, "IDEM-ADD-H-004"),
                400, 140007, "节点类型与上级层级不匹配");
        HttpResult updateMissing = updateMenu(
                token, String.valueOf(menuId), "999999", "菜单", "MENU", "sys:parent:menu", 1,
                "ENABLED", 0, "IDEM-ADD-H-005");
        assertApiError(updateMissing, 400, 140005, "上级节点不存在");
    }

    @Test
    @Tag("AC-MENU-01-16")
    void statusChangeUpdatesEffectiveMenuQueryResult() {
        long dirId = insertMenuRow(0L, "生效目录", 1, null, 1, 1, nowLocal());
        long menuId = insertMenuRow(dirId, "生效菜单", 2, "sys:eff:menu", 1, 1, nowLocal());
        long buttonId = insertMenuRow(menuId, "生效按钮", 3, "sys:eff:btn", 1, 1, nowLocal());
        String token = loginAsBuiltin("menu_effective_admin");
        assertThat(menuQueryApi.isEffective(buttonId)).isTrue();
        assertThat(menuQueryApi.findEffectiveMenuIdsByPermissionCodes(List.of("sys:eff:btn")))
                .containsExactly(buttonId);

        HttpResult disabled = updateMenuStatus(
                token, String.valueOf(menuId), "DISABLED", 0, "IDEM-ADD-EFF-001");
        assertThat(disabled.status()).isEqualTo(200);
        assertThat(menuQueryApi.isEffective(menuId)).isFalse();
        assertThat(menuQueryApi.isEffective(buttonId)).isFalse();
        assertThat(menuQueryApi.findEffectiveMenuIdsByPermissionCodes(List.of("sys:eff:btn"))).isEmpty();

        HttpResult enabled = updateMenuStatus(token, String.valueOf(menuId), "ENABLED", 1, "IDEM-ADD-EFF-002");
        assertThat(enabled.status()).isEqualTo(200);
        assertThat(menuQueryApi.isEffective(buttonId)).isTrue();
        assertThat(menuQueryApi.findEffectiveMenuIdsByPermissionCodes(List.of("sys:eff:btn")))
                .containsExactly(buttonId);
    }

    @Test
    @Tag("AC-MENU-01-16")
    void statusSameAsCurrentKeepsVersionAndWritesEnableAudit() {
        long menuId = insertMenuRow(0L, "当前启用菜单", 2, "sys:same:status", 1, 1, nowLocal());
        String token = loginAsBuiltin("menu_same_status_admin");

        HttpResult result = updateMenuStatus(token, String.valueOf(menuId), "ENABLED", 0, "IDEM-ADD-SAME-001");

        assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().path("data").path("enableStatus").asText()).isEqualTo("ENABLED");
        assertThat(result.body().path("data").path("version").asInt()).isZero();
        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT enable_status, version FROM menu_node WHERE id = ?", menuId);
        assertThat(((Number) row.get("enable_status")).intValue()).isEqualTo(1);
        assertThat(((Number) row.get("version")).intValue()).isZero();
        List<Map<String, Object>> logs = operationLogs(menuId, OP_ENABLE);
        assertThat(logs).hasSize(1);
        assertThat(logs.get(0).get("result_status")).isEqualTo(RESULT_SUCCESS);
    }

    @Test
    @Tag("AC-MENU-01-11")
    void updateAndStatusForbiddenWithoutPermission() {
        long menuId = insertMenuRow(0L, "受保护菜单", 2, "sys:protected:menu", 1, 1, nowLocal());
        String token = loginWithoutPermissions("menu_no_perm_update");

        assertApiError(updateMenu(
                token, String.valueOf(menuId), "0", "越权编辑", "MENU", "sys:protected:menu", 1,
                "ENABLED", 0, "IDEM-ADD-NOPERM-001"), 403, 100003, "无操作权限");
        assertApiError(updateMenuStatus(
                token, String.valueOf(menuId), "DISABLED", 0, "IDEM-ADD-NOPERM-002"),
                403, 100003, "无操作权限");
        JsonNode node = findNode(getMenus(loginAsBuiltin("menu_no_perm_reader")).body().path("data").path("menus"),
                String.valueOf(menuId));
        assertThat(node.path("menuName").asText()).isEqualTo("受保护菜单");
        assertThat(node.path("version").asInt()).isZero();
    }
}
