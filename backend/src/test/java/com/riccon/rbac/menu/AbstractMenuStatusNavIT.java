package com.riccon.rbac.menu;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import tools.jackson.databind.JsonNode;

/**
 * 菜单停用/启用后的权限生效与管理端导航联动集成测试基类：覆盖 TC-MENU-01-012/013 与 AC-MENU-01-07/08。
 * 由 MenuApiIT 继承执行，保持 TC 自动化标识 com.riccon.rbac.menu.MenuApiIT#方法名。
 */
abstract class AbstractMenuStatusNavIT extends AbstractMenuIntegrationTest {

    @Test
    @Tag("AC-MENU-01-07")
    void disableMenuRevokesOperationPermissionsAndNav() {
        long menuId = insertMenuRow(0L, "用户管理菜单", 2, "fixture:menu:page", 1, 1, nowLocal());
        long buttonId = insertMenuRow(menuId, "用户查询按钮", 3, "sys:user:list", 1, 1, nowLocal());
        long roleId = seedRole("MENU_NAV_DISABLE_ROLE", 0);
        grantMenus(roleId, menuId, buttonId);
        String userToken = loginWithRole("menu_nav_zhangsan", roleId);
        HttpResult beforeDisable = requestJson("GET", "/v1/users", null, userToken, null);
        assertThat(beforeDisable.status()).as("停用前响应 %s", beforeDisable.rawBody()).isEqualTo(200);
        assertThat(beforeDisable.body().path("code").asInt()).isZero();

        String adminToken = loginWithPermissions("menu_nav_disable_admin", PERMISSION_STATUS);
        HttpResult disabled = updateMenuStatus(
                adminToken, String.valueOf(menuId), "DISABLED", 0, "IDEM-NAV-012-001");
        assertThat(disabled.status()).as("停用响应 %s", disabled.rawBody()).isEqualTo(200);
        assertThat(disabled.body().path("code").asInt()).isZero();
        assertThat(disabled.body().path("message").asText()).isEqualTo("success");
        assertThat(disabled.body().path("data").path("menuId").asText()).isEqualTo(String.valueOf(menuId));
        assertThat(disabled.body().path("data").path("enableStatus").asText()).isEqualTo("DISABLED");
        assertThat(disabled.body().path("data").path("version").asInt()).isEqualTo(1);

        HttpResult protectedCall = requestJson("GET", "/v1/users", null, userToken, null);
        assertApiError(protectedCall, 403, 100003, "无操作权限");

        HttpResult permissions = requestJson("GET", "/v1/authz/permissions", null, userToken, null);
        assertThat(permissions.status()).isEqualTo(200);
        assertThat(permissions.body().path("code").asInt()).isZero();
        JsonNode permissionCodes = permissions.body().path("data").path("permissionCodes");
        assertThat(permissionCodes.isArray()).isTrue();
        assertThat(containsCode(permissionCodes, "fixture:menu:page")).isFalse();
        assertThat(containsCode(permissionCodes, "sys:user:list")).isFalse();

        HttpResult menus = requestJson("GET", "/v1/authz/menus", null, userToken, null);
        assertThat(menus.status()).isEqualTo(200);
        assertThat(menus.body().path("code").asInt()).isZero();
        JsonNode menuTree = menus.body().path("data").path("menus");
        assertThat(menuTree.isArray()).isTrue();
        assertThat(findNode(menuTree, String.valueOf(menuId))).isNull();
        assertThat(findNode(menuTree, String.valueOf(buttonId))).isNull();
    }

    @Test
    @Tag("AC-MENU-01-08")
    void reenableMenuRestoresEnabledChildButNotDisabledChild() {
        long menuId = insertMenuRow(0L, "用户管理菜单", 2, "fixture:menu:page", 1, 2, nowLocal());
        long enabledButtonId = insertMenuRow(menuId, "新增用户按钮", 3, "sys:user:list", 1, 1, nowLocal());
        long disabledButtonId = insertMenuRow(menuId, "删除用户按钮", 3, "sys:user:delete", 2, 2, nowLocal());
        long roleId = seedRole("MENU_NAV_ENABLE_ROLE", 0);
        grantMenus(roleId, menuId, enabledButtonId, disabledButtonId);
        String userToken = loginWithRole("menu_nav_lisi", roleId);
        assertApiError(
                requestJson("GET", "/v1/users", null, userToken, null), 403, 100003, "无操作权限");
        long targetUserId = seedEnabledUser(
                "menu_nav_delete_target", "menu_nav_delete_target_NAME", newTestPassword());

        String adminToken = loginWithPermissions("menu_nav_enable_admin", PERMISSION_STATUS);
        HttpResult enabled = updateMenuStatus(
                adminToken, String.valueOf(menuId), "ENABLED", 0, "IDEM-NAV-013-001");
        assertThat(enabled.status()).as("启用响应 %s", enabled.rawBody()).isEqualTo(200);
        assertThat(enabled.body().path("code").asInt()).isZero();
        assertThat(enabled.body().path("message").asText()).isEqualTo("success");
        assertThat(enabled.body().path("data").path("menuId").asText()).isEqualTo(String.valueOf(menuId));
        assertThat(enabled.body().path("data").path("enableStatus").asText()).isEqualTo("ENABLED");
        assertThat(enabled.body().path("data").path("version").asInt()).isEqualTo(1);

        HttpResult allowedList = requestJson("GET", "/v1/users", null, userToken, null);
        assertThat(allowedList.status()).as("允许访问响应 %s", allowedList.rawBody()).isEqualTo(200);
        assertThat(allowedList.body().path("code").asInt()).isZero();
        assertThat(allowedList.body().path("message").asText()).isEqualTo("success");
        assertThat(allowedList.body().path("data").path("list").isArray()).isTrue();

        HttpResult deniedDelete = requestJson(
                "DELETE",
                "/v1/users/" + targetUserId + "?version=0",
                null,
                userToken,
                idempotencyHeaders("IDEM-NAV-013-002"));
        assertApiError(deniedDelete, 403, 100003, "无操作权限");

        HttpResult permissions = requestJson("GET", "/v1/authz/permissions", null, userToken, null);
        assertThat(permissions.status()).isEqualTo(200);
        JsonNode permissionCodes = permissions.body().path("data").path("permissionCodes");
        assertThat(containsCode(permissionCodes, "fixture:menu:page")).isTrue();
        assertThat(containsCode(permissionCodes, "sys:user:list")).isTrue();
        assertThat(containsCode(permissionCodes, "sys:user:delete")).isFalse();

        HttpResult menus = requestJson("GET", "/v1/authz/menus", null, userToken, null);
        assertThat(menus.status()).isEqualTo(200);
        JsonNode menuTree = menus.body().path("data").path("menus");
        JsonNode menuNode = findNode(menuTree, String.valueOf(menuId));
        assertThat(menuNode).isNotNull();
        assertThat(menuNode.path("menuType").asText()).isEqualTo("MENU");
        assertThat(menuNode.path("children").size()).isEqualTo(1);
        JsonNode enabledChild = menuNode.path("children").get(0);
        assertThat(enabledChild.path("menuId").asText()).isEqualTo(String.valueOf(enabledButtonId));
        assertThat(enabledChild.path("permissionCode").asText()).isEqualTo("sys:user:list");
        assertThat(enabledChild.path("enableStatus").asText()).isEqualTo("ENABLED");
        assertThat(findNode(menuTree, String.valueOf(disabledButtonId))).isNull();

        Map<String, Object> disabledRow = jdbcTemplate.queryForMap(
                "SELECT enable_status, version FROM menu_node WHERE id = ?", disabledButtonId);
        assertThat(((Number) disabledRow.get("enable_status")).intValue()).isEqualTo(2);
        assertThat(((Number) disabledRow.get("version")).intValue()).isZero();
    }

    private void grantMenus(long roleId, long... menuIds) {
        for (long menuId : menuIds) {
            updateRow("INSERT INTO role_menu (role_id, menu_id) VALUES (?, ?)", roleId, menuId);
        }
    }

    private boolean containsCode(JsonNode codes, String code) {
        if (codes == null || !codes.isArray()) {
            return false;
        }
        for (JsonNode node : codes) {
            if (code.equals(node.asText())) {
                return true;
            }
        }
        return false;
    }
}
