package com.riccon.rbac.menu;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import tools.jackson.databind.JsonNode;

/**
 * 菜单管理接口集成测试：覆盖 API-RBAC-004-01 至 05 与 TC-MENU-01-001 至 011、014 至 029（TC-012/013 由 TASK-MENU-01-03 承接）。
 */
class MenuApiIT extends AbstractMenuIntegrationTest {

    @Test
    @Tag("AC-MENU-01-01")
    void menuTreeReturnsHierarchyAndSortOrder() {
        LocalDateTime t0 = nowLocal();
        long dirId = insertMenuRow(0L, "系统管理", 1, null, 1, 1, t0);
        long menu1 = insertMenuRow(dirId, "菜单管理", 2, "sys:menu", 1, 1, t0);
        long menu2 = insertMenuRow(dirId, "角色管理", 2, "sys:role", 1, 1, t0.plusHours(1));
        long button = insertMenuRow(menu2, "新增角色", 3, "sys:role:create", 1, 1, t0.plusHours(2));
        String token = loginAsBuiltin("menu_tree_admin");
        HttpResult result = getMenus(token);
        assertThat(result.status()).isEqualTo(200); assertThat(result.body().path("code").asInt()).isZero();
        assertThat(result.body().path("message").asText()).isEqualTo("success");
        JsonNode menus = result.body().path("data").path("menus");
        assertThat(menus.isArray()).isTrue();
        assertThat(menus.size()).isEqualTo(1);
        JsonNode root = menus.get(0);
        assertThat(root.path("menuId").asText()).isEqualTo(String.valueOf(dirId));
        assertThat(root.path("parentId").asText()).isEqualTo("0");
        assertThat(root.path("menuName").asText()).isEqualTo("系统管理");
        assertThat(root.path("menuType").asText()).isEqualTo("DIRECTORY");
        assertThat(root.path("permissionCode").isNull()).isTrue();
        assertThat(root.path("displayOrder").asInt()).isEqualTo(1);
        assertThat(root.path("enableStatus").asText()).isEqualTo("ENABLED");
        assertThat(root.path("version").asInt()).isZero();
        assertThat(root.path("createTime").asText()).contains("+08:00");
        assertThat(root.path("children").size()).isEqualTo(2);
        assertThat(root.path("children").get(0).path("menuId").asText()).isEqualTo(String.valueOf(menu1));
        assertThat(root.path("children").get(0).path("menuType").asText()).isEqualTo("MENU");
        assertThat(root.path("children").get(0).path("permissionCode").asText()).isEqualTo("sys:menu");
        assertThat(root.path("children").get(1).path("menuId").asText()).isEqualTo(String.valueOf(menu2));
        JsonNode buttonNode = root.path("children").get(1).path("children").get(0);
        assertThat(buttonNode.path("menuId").asText()).isEqualTo(String.valueOf(button));
        assertThat(buttonNode.path("menuType").asText()).isEqualTo("BUTTON");
        assertThat(buttonNode.path("permissionCode").asText()).isEqualTo("sys:role:create");
        for (String field : new String[] {
                "menuId", "parentId", "menuName", "menuType", "permissionCode", "displayOrder",
                "enableStatus", "version", "createTime", "children"
        }) {
            assertThat(buttonNode.has(field)).as("节点字段 %s", field).isTrue();
        }
    }

    @Test
    @Tag("AC-MENU-01-02")
    void emptyMenuTreeReturnsEmptyArray() {
        String token = loginAsBuiltin("menu_empty_admin");
        HttpResult result = getMenus(token);
        assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().path("code").asInt()).isZero();
        assertThat(result.body().path("message").asText()).isEqualTo("success");
        assertThat(result.body().path("data").path("menus").isArray()).isTrue(); assertThat(result.body().path("data").path("menus").size()).isZero();
    }

    @Test
    @Tag("AC-MENU-01-03")
    void createDirectoryMenuButtonHierarchySucceeds() {
        String token = loginAsBuiltin("menu_create_admin");
        HttpResult dir = createMenu(token, "0", "系统管理", "DIRECTORY", null, 1, null, "IDEM-MENU-003-A");
        assertThat(dir.status()).isEqualTo(200); assertThat(dir.body().path("code").asInt()).isZero();
        String dirId = dir.body().path("data").path("menuId").asText();
        assertThat(dirId).matches("^[1-9][0-9]*$");
        assertThat(dir.body().path("data").path("version").asInt()).isZero();
        HttpResult menu = createMenu(token, dirId, "菜单管理", "MENU", "sys:menu", 1, null, "IDEM-MENU-003-B");
        assertThat(menu.status()).isEqualTo(200); String menuId = menu.body().path("data").path("menuId").asText();
        assertThat(menu.body().path("data").path("version").asInt()).isZero();
        HttpResult button = createMenu(token, menuId, "新增菜单", "BUTTON", "sys:button", 1, null, "IDEM-MENU-003-C");
        assertThat(button.status()).isEqualTo(200); String buttonId = button.body().path("data").path("menuId").asText();
        assertThat(button.body().path("data").path("version").asInt()).isZero();
        JsonNode menus = getMenus(token).body().path("data").path("menus");
        JsonNode dirNode = findNode(menus, dirId);
        JsonNode menuNode = findNode(menus, menuId);
        JsonNode buttonNode = findNode(menus, buttonId);
        assertThat(dirNode.path("parentId").asText()).isEqualTo("0");
        assertThat(dirNode.path("permissionCode").isNull()).isTrue();
        assertThat(menuNode.path("parentId").asText()).isEqualTo(dirId);
        assertThat(menuNode.path("permissionCode").asText()).isEqualTo("sys:menu");
        assertThat(buttonNode.path("parentId").asText()).isEqualTo(menuId);
        assertThat(buttonNode.path("permissionCode").asText()).isEqualTo("sys:button");
        assertThat(dirNode.path("children").get(0).path("menuId").asText()).isEqualTo(menuId);
        assertThat(menuNode.path("children").get(0).path("menuId").asText()).isEqualTo(buttonId);
    }

    @Test
    @Tag("AC-MENU-01-04")
    void createMenuDuplicatePermissionCodeRejected() {
        long existingId = insertMenuRow(0L, "已有菜单", 2, "sys:menu", 1, 1, nowLocal());
        String token = loginAsBuiltin("menu_dup_code_admin");
        HttpResult result = createMenu(token, "0", "重复权限菜单", "MENU", "sys:menu", 2, null, "IDEM-MENU-004");
        assertApiError(result, 409, 140002, "权限标识已存在");
        assertThat(activeMenuCount()).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM menu_node WHERE is_deleted = 0 AND id = ?", Integer.class, existingId))
                .isEqualTo(1);
    }

    @Test
    @Tag("AC-MENU-01-04")
    void createMenuMissingPermissionCodeRejected() {
        long parentId = insertMenuRow(0L, "父目录", 1, null, 1, 1, nowLocal());
        String token = loginAsBuiltin("menu_missing_code_admin");
        HttpResult result = createMenu(
                token, String.valueOf(parentId), "缺标识菜单", "MENU", null, 1, null, "IDEM-MENU-005");
        assertApiError(result, 400, 140001, "权限标识必填");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM menu_node WHERE menu_name = '缺标识菜单'", Integer.class)).isZero();
    }

    @Test
    @Tag("AC-MENU-01-04")
    void createButtonUnderDirectoryRejected() {
        long dirId = insertMenuRow(0L, "目录", 1, null, 1, 1, nowLocal());
        String token = loginAsBuiltin("menu_btn_dir_admin");
        HttpResult result = createMenu(
                token, String.valueOf(dirId), "目录下按钮", "BUTTON", "sys:btn_under_dir", 1, null, "IDEM-MENU-006");
        assertApiError(result, 400, 140006, "按钮上级必须为菜单");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM menu_node WHERE permission_code = 'sys:btn_under_dir'", Integer.class)).isZero();
    }

    @Test
    @Tag("AC-MENU-01-04")
    void createSiblingMenuDuplicateNameRejected() {
        long dirId = insertMenuRow(0L, "目录", 1, null, 1, 1, nowLocal());
        insertMenuRow(dirId, "用户管理", 2, "sys:user:menu", 1, 1, nowLocal());
        String token = loginAsBuiltin("menu_dup_name_admin");
        HttpResult result = createMenu(
                token, String.valueOf(dirId), "用户管理", "MENU", "sys:user:menu2", 2, null, "IDEM-MENU-007");
        assertApiError(result, 409, 140003, "同级名称已存在");
        assertThat(activeMenuCount()).isEqualTo(2);
    }

    @Test
    @Tag("AC-MENU-01-04")
    void createMenuZeroDisplayOrderRejected() {
        long dirId = insertMenuRow(0L, "目录", 1, null, 1, 1, nowLocal());
        String token = loginAsBuiltin("menu_zero_order_admin");
        HttpResult result = createMenu(
                token, String.valueOf(dirId), "零顺序菜单", "MENU", "sys:zero:menu", 0, null, "IDEM-MENU-008");
        assertApiError(result, 400, 140004, "显示顺序必须为正整数");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM menu_node WHERE menu_name = '零顺序菜单'", Integer.class)).isZero();
    }

    @Test
    @Tag("AC-MENU-01-05")
    void updateMenuNameOrderCodeSucceedsWithAudit() {
        long menuId = insertMenuRow(0L, "用户管理", 2, "sys:user:menu", 1, 1, nowLocal());
        String token = loginAsBuiltin("menu_update_admin");
        HttpResult result = updateMenu(
                token, String.valueOf(menuId), "0", "账号管理", "MENU", "sys:account:menu", 2,
                "ENABLED", 0, "IDEM-MENU-009");
        assertThat(result.status()).isEqualTo(200); assertThat(result.body().path("code").asInt()).isZero();
        assertThat(result.body().path("data").path("menuId").asText()).isEqualTo(String.valueOf(menuId));
        assertThat(result.body().path("data").path("version").asInt()).isEqualTo(1);
        JsonNode node = findNode(getMenus(token).body().path("data").path("menus"), String.valueOf(menuId));
        assertThat(node.path("menuName").asText()).isEqualTo("账号管理");
        assertThat(node.path("permissionCode").asText()).isEqualTo("sys:account:menu");
        assertThat(node.path("displayOrder").asInt()).isEqualTo(2);
        List<Map<String, Object>> logs = operationLogs(menuId, OP_UPDATE);
        assertThat(logs).hasSize(1);
        assertThat(logs.get(0).get("result_status")).isEqualTo(RESULT_SUCCESS);
        String before = String.valueOf(logs.get(0).get("change_before"));
        String after = String.valueOf(logs.get(0).get("change_after"));
        assertThat(before).contains("用户管理", "sys:user:menu");
        assertThat(after).contains("账号管理", "sys:account:menu", "\"displayOrder\":2");
    }

    @Test
    @Tag("AC-MENU-01-06")
    void moveDirectoryUnderItsChildRejected() {
        long dirA = insertMenuRow(0L, "目录A", 1, null, 1, 1, nowLocal());
        long dirB = insertMenuRow(dirA, "目录B", 1, null, 1, 1, nowLocal());
        String token = loginAsBuiltin("menu_cycle_admin");
        HttpResult result = updateMenu(
                token, String.valueOf(dirA), String.valueOf(dirB), "目录A", "DIRECTORY", null, 1,
                "ENABLED", 0, "IDEM-MENU-010");
        assertApiError(result, 400, 140009, "不可移动到自身或下级节点");
        JsonNode nodeA = findNode(getMenus(token).body().path("data").path("menus"), String.valueOf(dirA));
        assertThat(nodeA.path("parentId").asText()).isEqualTo("0");
        assertThat(nodeA.path("version").asInt()).isZero();
    }

    @Test
    @Tag("AC-MENU-01-06")
    void updateMenuTypeImmutableRejected() {
        long menuId = insertMenuRow(0L, "菜单M", 2, "sys:menu:m", 1, 1, nowLocal());
        String token = loginAsBuiltin("menu_type_admin");
        HttpResult result = updateMenu(
                token, String.valueOf(menuId), "0", "菜单M", "BUTTON", "sys:menu:m", 1,
                "ENABLED", 0, "IDEM-MENU-011");
        assertApiError(result, 400, 140008, "节点类型不可修改");
        JsonNode node = findNode(getMenus(token).body().path("data").path("menus"), String.valueOf(menuId));
        assertThat(node.path("menuType").asText()).isEqualTo("MENU");
        assertThat(node.path("version").asInt()).isZero();
    }

    @Test
    @Tag("AC-MENU-01-09")
    void deleteMenuWithChildrenRejected() {
        long dirId = insertMenuRow(0L, "含子节点目录", 1, null, 1, 1, nowLocal());
        long childId = insertMenuRow(dirId, "下级菜单", 2, "sys:child:menu", 1, 1, nowLocal());
        String token = loginAsBuiltin("menu_del_children_admin");
        HttpResult result = deleteMenu(token, String.valueOf(dirId), "0", "IDEM-MENU-014");
        assertApiError(result, 409, 140010, "存在子节点，不可删除");
        JsonNode menus = getMenus(token).body().path("data").path("menus");
        assertThat(findNode(menus, String.valueOf(dirId))).isNotNull();
        assertThat(findNode(menus, String.valueOf(childId))).isNotNull();
    }

    @Test
    @Tag("AC-MENU-01-11")
    void menuCreateAndDeleteForbiddenWithoutPermission() {
        long dirId = insertMenuRow(0L, "目录", 1, null, 1, 1, nowLocal());
        long menuId = insertMenuRow(dirId, "菜单", 2, "sys:menu:forbid", 1, 1, nowLocal());
        long buttonId = insertMenuRow(menuId, "按钮", 3, "sys:button:forbid", 1, 1, nowLocal());
        String lisiToken = loginWithoutPermissions("menu_lisi");
        HttpResult createResult = createMenu(
                lisiToken, String.valueOf(dirId), "越权菜单", "MENU", "sys:forbid:menu", 1, null, "IDEM-MENU-016-A");
        HttpResult deleteResult = deleteMenu(lisiToken, String.valueOf(buttonId), "0", "IDEM-MENU-016-B");
        assertApiError(createResult, 403, 100003, "无操作权限");
        assertApiError(deleteResult, 403, 100003, "无操作权限");
        assertThat(activeMenuCount()).isEqualTo(3);
        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT menu_name, version, is_deleted FROM menu_node WHERE id = ?", buttonId);
        assertThat(String.valueOf(row.get("menu_name"))).isEqualTo("按钮");
        assertThat(((Number) row.get("version")).intValue()).isZero();
        assertThat(((Number) row.get("is_deleted")).intValue()).isZero();
    }

    @Test
    @Tag("AC-MENU-01-12")
    void createChildUnderButtonRejected() {
        long dirId = insertMenuRow(0L, "目录", 1, null, 1, 1, nowLocal());
        long menuId = insertMenuRow(dirId, "菜单", 2, "sys:menu:parent", 1, 1, nowLocal());
        long buttonId = insertMenuRow(menuId, "按钮", 3, "sys:button:parent", 1, 1, nowLocal());
        String token = loginAsBuiltin("menu_child_btn_admin");
        HttpResult result = createMenu(
                token, String.valueOf(buttonId), "按钮子节点", "BUTTON", "sys:child_btn", 1, null, "IDEM-MENU-017");
        assertApiError(result, 400, 140011, "按钮不可包含子节点");
        assertThat(activeMenuCount()).isEqualTo(3);
    }

    @Test
    @Tag("AC-MENU-01-13")
    void disabledMenuPermissionCodeStillUnique() {
        insertMenuRow(0L, "停用菜单", 2, "sys:disabled", 1, 2, nowLocal());
        String token = loginAsBuiltin("menu_disabled_code_admin");
        HttpResult result = createMenu(
                token, "0", "重复停用标识", "MENU", "sys:disabled", 2, null, "IDEM-MENU-018");
        assertApiError(result, 409, 140002, "权限标识已存在");
        assertThat(activeMenuCount()).isEqualTo(1);
    }

    @Test
    @Tag("AC-MENU-01-14")
    void updateMenuSiblingDuplicateNameRejected() {
        long dirId = insertMenuRow(0L, "目录", 1, null, 1, 1, nowLocal());
        insertMenuRow(dirId, "用户管理", 2, "sys:menu:a", 1, 1, nowLocal());
        long menuB = insertMenuRow(dirId, "角色管理", 2, "sys:menu:b", 2, 1, nowLocal());
        String token = loginAsBuiltin("menu_dup_upd_admin");
        HttpResult result = updateMenu(
                token, String.valueOf(menuB), String.valueOf(dirId), "用户管理", "MENU", "sys:menu:b",
                2, "ENABLED", 0, "IDEM-MENU-019");
        assertApiError(result, 409, 140003, "同级名称已存在");
        JsonNode nodeB = findNode(getMenus(token).body().path("data").path("menus"), String.valueOf(menuB));
        assertThat(nodeB.path("menuName").asText()).isEqualTo("角色管理");
        assertThat(nodeB.path("version").asInt()).isZero();
    }

    @Test
    @Tag("AC-MENU-01-15")
    void moveMenuToAnotherDirectorySucceedsAndAudits() {
        long dirA = insertMenuRow(0L, "目录A", 1, null, 1, 1, nowLocal());
        long dirB = insertMenuRow(0L, "目录B", 1, null, 2, 1, nowLocal());
        long menuId = insertMenuRow(dirA, "菜单M", 2, "sys:menu:m", 1, 1, nowLocal());
        String token = loginAsBuiltin("menu_move_admin");
        HttpResult result = updateMenu(
                token, String.valueOf(menuId), String.valueOf(dirB), "菜单M", "MENU", "sys:menu:m",
                1, "ENABLED", 0, "IDEM-MENU-020");
        assertThat(result.status()).isEqualTo(200); assertThat(result.body().path("data").path("menuId").asText()).isEqualTo(String.valueOf(menuId));
        assertThat(result.body().path("data").path("version").asInt()).isEqualTo(1);
        JsonNode menus = getMenus(token).body().path("data").path("menus");
        JsonNode nodeA = findNode(menus, String.valueOf(dirA));
        JsonNode nodeB = findNode(menus, String.valueOf(dirB));
        assertThat(nodeA.path("children").size()).isZero();
        assertThat(nodeB.path("children").get(0).path("menuId").asText()).isEqualTo(String.valueOf(menuId));
        JsonNode moved = nodeB.path("children").get(0);
        assertThat(moved.path("parentId").asText()).isEqualTo(String.valueOf(dirB));
        List<Map<String, Object>> logs = operationLogs(menuId, OP_UPDATE);
        assertThat(logs).hasSize(1);
        assertThat(String.valueOf(logs.get(0).get("change_before")))
                .contains("\"parentId\":\"" + dirA + "\"");
        assertThat(String.valueOf(logs.get(0).get("change_after")))
                .contains("\"parentId\":\"" + dirB + "\"");
    }

    @Test
    @Tag("AC-MENU-01-16")
    void menuWritesAndFailureWriteCompleteAuditRecords() {
        long dirId = insertMenuRow(0L, "审计目录", 1, null, 1, 1, nowLocal());
        String token = loginAsBuiltin("menu_audit_admin");
        long userId = jdbcTemplate.queryForObject(
                "SELECT id FROM user_account WHERE login_account = 'menu_audit_admin'", Long.class);
        HttpResult created = createMenu(
                token, String.valueOf(dirId), "审计菜单", "MENU", "sys:audit:menu", 1, null, "IDEM-MENU-021-A");
        assertThat(created.status()).isEqualTo(200);
        long menuId = Long.parseLong(created.body().path("data").path("menuId").asText());
        HttpResult disabled = updateMenuStatus(token, String.valueOf(menuId), "DISABLED", 0, "IDEM-MENU-021-B");
        assertThat(disabled.status()).isEqualTo(200);
        assertThat(disabled.body().path("data").path("enableStatus").asText()).isEqualTo("DISABLED");
        assertThat(disabled.body().path("data").path("version").asInt()).isEqualTo(1);
        HttpResult enabled = updateMenuStatus(token, String.valueOf(menuId), "ENABLED", 1, "IDEM-MENU-021-C");
        assertThat(enabled.status()).isEqualTo(200);
        assertThat(enabled.body().path("data").path("enableStatus").asText()).isEqualTo("ENABLED");
        assertThat(enabled.body().path("data").path("version").asInt()).isEqualTo(2);
        HttpResult duplicate = createMenu(
                token, String.valueOf(dirId), "重复审计菜单", "MENU", "sys:audit:menu", 2, null, "IDEM-MENU-021-D");
        assertApiError(duplicate, 409, 140002, "权限标识已存在");
        List<Map<String, Object>> logs = allMenuOperationLogs();
        assertThat(logs).hasSize(4);
        assertThat(logs).allSatisfy(row -> {
            assertThat(((Number) row.get("module_type")).intValue()).isEqualTo(MODULE_MENU);
            assertThat(((Number) row.get("target_type")).intValue()).isEqualTo(TARGET_MENU);
            assertThat(((Number) row.get("operator_id")).longValue()).isEqualTo(userId);
            assertThat(String.valueOf(row.get("operator_account"))).isNotBlank();
            assertThat(String.valueOf(row.get("source_ip"))).isNotBlank();
            assertThat(row.get("operate_time")).isNotNull();
            String before = String.valueOf(row.get("change_before"));
            String after = String.valueOf(row.get("change_after"));
            assertThat(before).startsWith("{").endsWith("}");
            assertThat(after).startsWith("{").endsWith("}");
            assertThat(before + after).doesNotContainIgnoringCase("password").doesNotContainIgnoringCase("token");
        });
        assertThat(logs.stream().filter(row -> Integer.valueOf(OP_CREATE).equals(row.get("operation_type"))
                && Integer.valueOf(RESULT_SUCCESS).equals(row.get("result_status"))
                && String.valueOf(menuId).equals(String.valueOf(row.get("target_id")))).count()).isEqualTo(1);
        assertThat(logs.stream().filter(row -> Integer.valueOf(OP_DISABLE).equals(row.get("operation_type"))
                && Integer.valueOf(RESULT_SUCCESS).equals(row.get("result_status"))).count()).isEqualTo(1);
        assertThat(logs.stream().filter(row -> Integer.valueOf(OP_ENABLE).equals(row.get("operation_type"))
                && Integer.valueOf(RESULT_SUCCESS).equals(row.get("result_status"))).count()).isEqualTo(1);
        Map<String, Object> failure = logs.stream()
                .filter(row -> Integer.valueOf(RESULT_FAILURE).equals(row.get("result_status")))
                .findFirst().orElseThrow();
        assertThat(failure.get("operation_type")).isEqualTo(OP_CREATE);
        assertThat(String.valueOf(failure.get("failure_reason"))).contains("权限标识已存在");
    }

    @Test
    @Tag("AC-MENU-01-17")
    void sameDisplayOrderMenusOrderedByCreateTime() {
        LocalDateTime t0 = nowLocal();
        long dirId = insertMenuRow(0L, "排序目录", 1, null, 1, 1, t0);
        long oldId = insertMenuRow(dirId, "菜单旧", 2, "sys:sort:old", 5, 1, t0);
        long newId = insertMenuRow(dirId, "菜单新", 2, "sys:sort:new", 5, 1, t0.plusHours(1));
        String token = loginAsBuiltin("menu_sort_admin");
        HttpResult result = getMenus(token);
        assertThat(result.status()).isEqualTo(200); JsonNode dirNode = findNode(result.body().path("data").path("menus"), String.valueOf(dirId));
        JsonNode children = dirNode.path("children");
        assertThat(children.size()).isEqualTo(2);
        assertThat(children.get(0).path("menuId").asText()).isEqualTo(String.valueOf(oldId));
        assertThat(children.get(1).path("menuId").asText()).isEqualTo(String.valueOf(newId));
        assertThat(children.get(0).path("displayOrder").asInt()).isEqualTo(5);
        assertThat(children.get(1).path("displayOrder").asInt()).isEqualTo(5);
    }

    @Test
    @Tag("AC-MENU-01-03")
    void createMenuSameKeyReplayReturnsFirstResult() {
        long dirId = insertMenuRow(0L, "目录024", 1, null, 1, 1, nowLocal());
        String token = loginAsBuiltin("menu_replay_admin");
        String key = "IDEM-MENU-024";
        HttpResult first = createMenu(
                token, String.valueOf(dirId), "菜单024", "MENU", "sys:menu:replay024", 1, null, key);
        assertThat(first.status()).isEqualTo(200); assertThat(first.body().path("code").asInt()).isZero();
        assertThat(header(first, "Idempotent-Replay")).isNull();
        String menuId = first.body().path("data").path("menuId").asText();
        assertThat(first.body().path("data").path("version").asInt()).isZero();
        HttpResult replay = createMenu(
                token, String.valueOf(dirId), "菜单024", "MENU", "sys:menu:replay024", 1, null, key);
        assertThat(replay.status()).isEqualTo(200); assertThat(replay.body().path("code").asInt()).isZero();
        assertThat(replay.body().path("data").path("menuId").asText()).isEqualTo(menuId);
        assertThat(replay.body().path("data").path("version").asInt()).isZero();
        assertThat(header(replay, "Idempotent-Replay")).isEqualTo("true");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM menu_node WHERE permission_code = 'sys:menu:replay024' AND is_deleted = 0",
                Integer.class)).isEqualTo(1);
        assertThat(operationLogs(Long.parseLong(menuId), OP_CREATE)).hasSize(1);
    }

    @Test
    @Tag("AC-MENU-01-03")
    void createMenuSameKeyDifferentPayloadConflict() {
        long dirId = insertMenuRow(0L, "目录025", 1, null, 1, 1, nowLocal());
        String token = loginAsBuiltin("menu_replay_conflict_admin");
        String key = "IDEM-MENU-025";
        assertThat(createMenu(
                token, String.valueOf(dirId), "菜单025A", "MENU", "sys:menu:replay025", 1, null, key)
                .status()).isEqualTo(200);
        HttpResult conflict = createMenu(
                token, String.valueOf(dirId), "菜单025B", "MENU", "sys:menu:replay025", 1, null, key);
        assertApiError(conflict, 409, 100006, "幂等键对应的请求参数不一致");
        assertThat(header(conflict, "Idempotent-Replay")).isNull();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM menu_node WHERE permission_code = 'sys:menu:replay025' AND is_deleted = 0",
                Integer.class)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM menu_node WHERE menu_name = '菜单025B'", Integer.class)).isZero();
    }

    @Test
    @Tag("AC-MENU-01-03")
    void createMenuCrossUserSameKeyConflict() {
        long dirId = insertMenuRow(0L, "目录026", 1, null, 1, 1, nowLocal());
        String admin1 = loginAsBuiltin("menu_replay_admin1");
        String admin2 = loginAsBuiltin("menu_replay_admin2");
        String key = "IDEM-MENU-026";
        assertThat(createMenu(
                admin1, String.valueOf(dirId), "菜单026", "MENU", "sys:menu:replay026", 1, null, key)
                .status()).isEqualTo(200);
        HttpResult conflict = createMenu(
                admin2, String.valueOf(dirId), "菜单026B", "MENU", "sys:menu:replay026b", 2, null, key);
        assertApiError(conflict, 409, 100006, "幂等键对应的请求参数不一致");
        assertThat(conflict.body().path("data").isNull()).isTrue();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM menu_node WHERE permission_code = 'sys:menu:replay026' AND is_deleted = 0",
                Integer.class)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM menu_node WHERE permission_code = 'sys:menu:replay026b'", Integer.class))
                .isZero();
    }

    @Test
    @Tag("AC-MENU-01-05")
    void menuWriteStaleVersionConflict() {
        long menuId = insertMenuRow(0L, "菜单M", 2, "sys:menu:stale", 1, 1, nowLocal());
        jdbcTemplate.update("UPDATE menu_node SET version = 4 WHERE id = ?", menuId);
        String token = loginAsBuiltin("menu_stale_admin");
        HttpResult update = updateMenu(
                token, String.valueOf(menuId), "0", "菜单M改", "MENU", "sys:menu:stale", 2,
                "ENABLED", 3, "IDEM-MENU-027-A");
        HttpResult status = updateMenuStatus(token, String.valueOf(menuId), "DISABLED", 3, "IDEM-MENU-027-B");
        HttpResult delete = deleteMenu(token, String.valueOf(menuId), "3", "IDEM-MENU-027-C");
        assertApiError(update, 409, 100005, "资源状态冲突");
        assertApiError(status, 409, 100005, "资源状态冲突");
        assertApiError(delete, 409, 100005, "资源状态冲突");
        JsonNode node = findNode(getMenus(token).body().path("data").path("menus"), String.valueOf(menuId));
        assertThat(node).isNotNull();
        assertThat(node.path("menuName").asText()).isEqualTo("菜单M");
        assertThat(node.path("enableStatus").asText()).isEqualTo("ENABLED");
        assertThat(node.path("version").asInt()).isEqualTo(4);
    }

    @Test
    @Tag("AC-MENU-01-03")
    void createMenuMissingIdempotencyKeyRejected() {
        long dirId = insertMenuRow(0L, "目录028", 1, null, 1, 1, nowLocal());
        String token = loginAsBuiltin("menu_no_header_admin");
        HttpResult result = createMenu(
                token, String.valueOf(dirId), "菜单028", "MENU", "sys:menu:noheader028", 1, null, null);
        assertApiError(result, 400, 100001, "请求参数不合法");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM menu_node WHERE permission_code = 'sys:menu:noheader028'", Integer.class))
                .isZero();
    }

    @Test
    @Tag("AC-MENU-01-03")
    void menuWriteEndpointsIdempotencyMatrix() {
        String admin1 = loginAsBuiltin("menu_matrix_admin1");
        String admin2 = loginAsBuiltin("menu_matrix_admin2");
        long dirId = insertMenuRow(0L, "矩阵目录", 1, null, 1, 1, nowLocal());
        assertCreateMatrix(admin1, admin2, dirId);
        assertUpdateMatrix(admin1, admin2, dirId);
        assertStatusMatrix(admin1, admin2, dirId);
        assertDeleteMatrix(admin1, admin2, dirId);
    }

    @Test
    @Tag("AC-MENU-01-10")
    void deleteButtonRemovesRoleAssignmentsAndAuditsAffectedTwo() {
        MenuDeleteRoleCleanupIT.assertDeleteButtonRemovesRoleAssignmentsAndAudits(this);
    }
}
