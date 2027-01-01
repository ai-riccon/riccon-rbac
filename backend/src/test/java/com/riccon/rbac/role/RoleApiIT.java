package com.riccon.rbac.role;
import static org.assertj.core.api.Assertions.assertThat;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
/**
 * 角色管理与权限分配接口集成测试，覆盖 AC-ROLE-01-01 至 AC-ROLE-01-16 与 TC-ROLE-01-001 至 030。
 */
class RoleApiIT extends AbstractRoleIntegrationTest {
    @Test
    @Tag("AC-ROLE-01-01")
    void listAndFilterRolesReturnSummaryFieldsAndDetail() {
        String admin = loginWithPermissions("role_list", PERMISSION_LIST);
        long auditor = seedRole("审计管理员", "AUDITOR", 1, 4, 0); seedRole("运营", "OPERATOR", 2, 1, 0);
        long menuId = seedMenuRow(0L, "用户管理", 2, "sys:user:menu", 1); assignRoleMenu(auditor, menuId);
        HttpResult all = getRoles(admin, "pageNum=1&pageSize=20");
        assertThat(all.status()).isEqualTo(200); assertThat(all.body().path("code").asInt()).isZero();
        JsonNode list = all.body().path("data").path("list");
        assertThat(all.body().path("data").path("total").asInt()).isGreaterThanOrEqualTo(2);
        for (JsonNode item : list) {
            assertThat(item.has("roleId")).isTrue(); assertThat(item.has("roleName")).isTrue();
            assertThat(item.has("roleCode")).isTrue(); assertThat(item.has("enableStatus")).isTrue();
            assertThat(item.has("dataScopeType")).isTrue(); assertThat(item.has("customDeptIds")).isTrue();
            assertThat(item.has("remark")).isTrue(); assertThat(item.has("isBuiltin")).isTrue();
            assertThat(item.has("userCount")).isTrue(); assertThat(item.has("version")).isTrue();
        }
        HttpResult byName = getRoles(admin, "roleName=审计管理员");
        assertThat(byName.body().path("data").path("total").asInt()).isEqualTo(1);
        JsonNode auditorItem = byName.body().path("data").path("list").get(0);
        assertThat(auditorItem.path("roleCode").asText()).isEqualTo("AUDITOR");
        assertThat(auditorItem.path("enableStatus").asText()).isEqualTo("ENABLED");
        assertThat(auditorItem.path("dataScopeType").asText()).isEqualTo("SELF");
        assertThat(auditorItem.path("isBuiltin").asBoolean()).isFalse();
        assertThat(auditorItem.path("remark").asText()).isEmpty();
        assertThat(auditorItem.path("customDeptIds").isArray()).isTrue();
        assertThat(byName.body().path("data").path("total").asInt()).isEqualTo(1);
        HttpResult byCode = getRoles(admin, "roleCode=AUDITOR");
        assertThat(byCode.body().path("data").path("total").asInt()).isEqualTo(1);
        assertThat(byCode.body().path("data").path("list").get(0).path("roleName").asText()).isEqualTo("审计管理员");
        HttpResult enabled = getRoles(admin, "enableStatus=ENABLED");
        assertThat(enabled.body().path("data").path("list").toString()).contains("AUDITOR").doesNotContain("OPERATOR");
        assertThat(byName.body().path("data").path("total").asInt()).isEqualTo(1);
        HttpResult detail = getRoleDetail(admin, String.valueOf(auditor)); assertThat(detail.status()).isEqualTo(200);
        JsonNode data = detail.body().path("data");
        assertThat(data.path("roleId").asText()).isEqualTo(String.valueOf(auditor));
        assertThat(data.path("roleName").asText()).isEqualTo("审计管理员");
        assertThat(data.path("roleCode").asText()).isEqualTo("AUDITOR");
        assertThat(data.path("enableStatus").asText()).isEqualTo("ENABLED");
        assertThat(data.path("dataScopeType").asText()).isEqualTo("SELF");
        assertThat(data.path("customDeptIds").isArray()).isTrue(); assertThat(data.path("remark").asText()).isEmpty();
        assertThat(data.path("isBuiltin").asBoolean()).isFalse(); assertThat(data.path("userCount").asInt()).isZero();
        assertThat(data.path("version").asInt()).isZero(); assertThat(data.path("permissionItems").size()).isEqualTo(1);
        assertThat(data.path("permissionItems").get(0).path("menuId").asText()).isEqualTo(String.valueOf(menuId));
    }
    @Test @Tag("AC-ROLE-01-02")
    void createRoleDefaultsEnabledSelfScopeAndAssignsMenus() {
        String admin = loginWithPermissions("role_create", PERMISSION_CREATE, PERMISSION_LIST);
        long menuId = seedMenuRow(0L, "用户管理", 2, "sys:user:list", 1);
        long buttonId = seedMenuRow(menuId, "新增用户", 3, "sys:user:create", 1);
        Map<String, Object> request = createBody("测试角色", "TEST_ROLE_002");
        request.put("menuIds", List.of(String.valueOf(menuId), String.valueOf(buttonId)));
        HttpResult created = createRole(admin, request, "IDEM-ROLE-002");
        assertThat(created.status()).isEqualTo(200); assertThat(created.body().path("code").asInt()).isZero();
        String roleId = created.body().path("data").path("roleId").asText();
        assertThat(roleId).matches("^[1-9][0-9]*$");
        assertThat(created.body().path("data").path("version").asInt()).isZero();
        HttpResult detail = getRoleDetail(admin, roleId); JsonNode data = detail.body().path("data");
        assertThat(data.path("enableStatus").asText()).isEqualTo("ENABLED");
        assertThat(data.path("dataScopeType").asText()).isEqualTo("SELF");
        assertThat(data.path("customDeptIds").size()).isZero(); assertThat(data.path("permissionItems").toString())
                .contains(String.valueOf(menuId)).contains(String.valueOf(buttonId));
        assertThat(data.path("userCount").asInt()).isZero();
        assertThat(successAuditCount(Long.parseLong(roleId), OP_CREATE)).isEqualTo(1);
        List<Map<String, Object>> logs = operationLogs(Long.parseLong(roleId), OP_CREATE);
        assertThat(((Number) logs.get(0).get("module_type")).intValue()).isEqualTo(MODULE_ROLE);
        assertThat(((Number) logs.get(0).get("target_type")).intValue()).isEqualTo(TARGET_ROLE);
        assertThat(String.valueOf(logs.get(0).get("result_status"))).isEqualTo(String.valueOf(RESULT_SUCCESS));
    }
    @Test
    @Tag("AC-ROLE-01-03")
    void createRoleDuplicateCodeRejected() {
        String admin = loginWithPermissions("role_dup_code", PERMISSION_CREATE); seedRole("已有审计", "AUDITOR", 1, 4, 0);
        int before = activeRoleCount();
        HttpResult result = createRole(admin, createBody("新角色", "AUDITOR"), "IDEM-ROLE-003");
        assertApiError(result, 409, 130002, "角色编码已存在"); assertThat(activeRoleCount()).isEqualTo(before);
    }
    @Test
    @Tag("AC-ROLE-01-03")
    void createRoleBlankNameOrCodeRejected() {
        String admin = loginWithPermissions("role_blank", PERMISSION_CREATE); int before = activeRoleCount();
        HttpResult blankName = createRole(admin, createBody("", "BLANK_NAME"), "IDEM-ROLE-004A");
        HttpResult blankCode = createRole(admin, createBody("空白编码角色", ""), "IDEM-ROLE-004B");
        assertApiError(blankName, 400, 130013, "角色名称必填"); assertApiError(blankCode, 400, 130014, "角色编码必填");
        assertThat(activeRoleCount()).isEqualTo(before);
    }
    @Test @Tag("AC-ROLE-01-04")
    void updateRoleNameAndRemarkSucceedsWithAudit() {
        String admin = loginWithPermissions("role_update", PERMISSION_UPDATE, PERMISSION_LIST);
        long roleId = seedRole("运营", "OPERATOR", 1, 4, 0);
        jdbcTemplate.update("UPDATE role_info SET remark = '旧说明' WHERE id = ?", roleId);
        Map<String, Object> request = body("roleName", "运营管理员", "roleCode", "OPERATOR", "remark", "新说明", "version", 0);
        HttpResult result = updateRole(admin, String.valueOf(roleId), request, "IDEM-ROLE-005");
        assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().path("data").path("roleId").asText()).isEqualTo(String.valueOf(roleId));
        assertThat(result.body().path("data").path("version").asInt()).isEqualTo(1);
        JsonNode detail = getRoleDetail(admin, String.valueOf(roleId)).body().path("data");
        assertThat(detail.path("roleName").asText()).isEqualTo("运营管理员");
        assertThat(detail.path("remark").asText()).isEqualTo("新说明");
        assertThat(detail.path("roleCode").asText()).isEqualTo("OPERATOR");
        List<Map<String, Object>> logs = operationLogs(roleId, OP_UPDATE); assertThat(logs).hasSize(1);
        assertThat(String.valueOf(logs.get(0).get("change_before"))).contains("运营", "旧说明").doesNotContain("新说明");
        assertThat(String.valueOf(logs.get(0).get("change_after"))).contains("运营管理员", "新说明");
    }
    @Test
    @Tag("AC-ROLE-01-05")
    void updateRoleCodeImmutableRejected() {
        String admin = loginWithPermissions("role_code_immutable", PERMISSION_UPDATE, PERMISSION_LIST);
        long roleId = seedRole("运营", "OPERATOR", 1, 4, 0); Map<String, Object> request = body(
                "roleName", "运营", "roleCode", "OPERATOR_NEW", "remark", "原说明", "version", 0);
        HttpResult result = updateRole(admin, String.valueOf(roleId), request, "IDEM-ROLE-006");
        assertApiError(result, 400, 130003, "角色编码不可修改");
        JsonNode detail = getRoleDetail(admin, String.valueOf(roleId)).body().path("data");
        assertThat(detail.path("roleCode").asText()).isEqualTo("OPERATOR");
        assertThat(detail.path("version").asInt()).isZero();
    }
    @Test @Tag("AC-ROLE-01-05")
    void updateBuiltinRoleRejected() {
        String admin = loginWithPermissions("role_builtin_edit", PERMISSION_UPDATE, PERMISSION_LIST);
        long roleId = seedRole("超级管理员", "SUPER_ADMIN", 1, 1, 1); Map<String, Object> request = body(
                "roleName", "已修改内置角色", "roleCode", "SUPER_ADMIN", "remark", "尝试编辑", "version", 0);
        HttpResult result = updateRole(admin, String.valueOf(roleId), request, "IDEM-ROLE-007");
        assertApiError(result, 409, 130004, "内置角色不可修改");
        JsonNode detail = getRoleDetail(admin, String.valueOf(roleId)).body().path("data");
        assertThat(detail.path("roleName").asText()).isEqualTo("超级管理员");
        assertThat(detail.path("roleCode").asText()).isEqualTo("SUPER_ADMIN");
        assertThat(detail.path("remark").asText()).isEmpty(); assertThat(detail.path("version").asInt()).isZero();
    }
    @Test @Tag("AC-ROLE-01-06")
    void assignMenuAndButtonGrantsAccessWithoutRelogin() {
        String admin = loginWithPermissions("role_assign_grant", PERMISSION_ASSIGN);
        long roleId = seedRole("运营", "OPERATOR_GRANT", 1, 4, 0); String password = newTestPassword();
        long userId = createUserWithPassword("zhangsan_grant", password); assignUserRole(userId, roleId);
        String zhangsanToken = loginAndGetToken("zhangsan_grant", password);
        long menuId = seedMenuRow(0L, "用户管理", 2, "sys:test:query", 1);
        long buttonId = seedMenuRow(menuId, "新增用户", 3, "sys:test:write", 1);
        assertApiError(requestJson("POST", "/v1/platform-probe/write", null, zhangsanToken, null),
                403, 100003, "无操作权限"); Map<String, Object> request = body(
                "menuIds", List.of(String.valueOf(menuId), String.valueOf(buttonId)), "version", 0);
        HttpResult result = assignMenus(admin, String.valueOf(roleId), request, "IDEM-ROLE-008");
        assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().path("data").path("version").asInt()).isEqualTo(1);
        HttpResult probe = requestJson("POST", "/v1/platform-probe/write", null, zhangsanToken, null);
        assertThat(probe.status()).isEqualTo(200); assertThat(successAuditCount(roleId, OP_ASSIGN)).isEqualTo(1);
    }
    @Test @Tag("AC-ROLE-01-07")
    void revokeButtonPermissionDeniesAccessWithoutRelogin() {
        String admin = loginWithPermissions("role_assign_revoke", PERMISSION_ASSIGN);
        long roleId = seedRole("运营", "OPERATOR_REVOKE", 1, 4, 0);
        long menuId = seedMenuRow(0L, "用户管理", 2, "sys:test:query", 1);
        long buttonId = seedMenuRow(menuId, "新增用户", 3, "sys:test:write", 1); assignRoleMenu(roleId, menuId);
        assignRoleMenu(roleId, buttonId); String password = newTestPassword();
        long userId = createUserWithPassword("zhangsan_revoke", password); assignUserRole(userId, roleId);
        String zhangsanToken = loginAndGetToken("zhangsan_revoke", password);
        assertThat(requestJson("POST", "/v1/platform-probe/write", null, zhangsanToken, null).status()).isEqualTo(200);
        HttpResult result = assignMenus(
                admin, String.valueOf(roleId), body("menuIds", List.of(String.valueOf(menuId)), "version", 0),
                "IDEM-ROLE-009"); assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().path("data").path("version").asInt()).isEqualTo(1);
        assertApiError(requestJson("POST", "/v1/platform-probe/write", null, zhangsanToken, null),
                403, 100003, "无操作权限");
    }
    @Test @Tag("AC-ROLE-01-08")
    void assignDisabledMenuOrButtonUnderDisabledMenuRejected() {
        String admin = loginWithPermissions("role_assign_invalid", PERMISSION_ASSIGN, PERMISSION_LIST);
        long roleId = seedRole("运营", "OPERATOR_DISABLED_MENU", 1, 4, 0);
        long baseMenu = seedMenuRow(0L, "基础菜单", 2, "sys:base:menu", 1); assignRoleMenu(roleId, baseMenu);
        long disabledMenu = seedMenuRow(0L, "停用菜单", 2, "sys:disabled:menu", 2);
        long buttonUnderDisabled = seedMenuRow(disabledMenu, "启用按钮", 3, "sys:disabled:btn", 1);
        HttpResult first = assignMenus(admin, String.valueOf(roleId), body(
                "menuIds", List.of(String.valueOf(baseMenu), String.valueOf(disabledMenu)), "version", 0),
                "IDEM-ROLE-010A"); HttpResult second = assignMenus(admin, String.valueOf(roleId), body(
                "menuIds", List.of(String.valueOf(baseMenu), String.valueOf(buttonUnderDisabled)), "version", 0),
                "IDEM-ROLE-010B");
        assertApiError(first, 400, 130009, "仅可分配生效状态的权限项"); assertApiError(second, 400, 130009, "仅可分配生效状态的权限项");
        HttpResult detail = getRoleDetail(admin, String.valueOf(roleId));
        assertThat(detail.body().path("data").path("permissionItems").size()).isEqualTo(1);
        assertThat(detail.body().path("data").path("permissionItems").get(0).path("menuId").asText())
                .isEqualTo(String.valueOf(baseMenu));
        assertThat(detail.body().path("data").path("version").asInt()).isZero();
    }
    @Test @Tag("AC-ROLE-01-09")
    void modifyBuiltinRoleMenusRejected() {
        String admin = loginWithPermissions("role_builtin_menus", PERMISSION_ASSIGN);
        long builtinId = seedRole("超级管理员", "SUPER_ADMIN_MENUS", 1, 1, 1);
        long menuId = seedMenuRow(0L, "用户管理", 2, "sys:user:menu", 1);
        HttpResult first = assignMenus(admin, String.valueOf(builtinId),
                body("menuIds", List.of(String.valueOf(menuId)), "version", 0), "IDEM-ROLE-011A");
        HttpResult second = assignMenus(admin, String.valueOf(builtinId),
                body("menuIds", List.of(), "version", 0), "IDEM-ROLE-011B");
        assertApiError(first, 409, 130007, "内置角色不可修改其权限项"); assertApiError(second, 409, 130007, "内置角色不可修改其权限项");
        assertThat(roleMenuIds(builtinId)).isEmpty();
    }
    @Test @Tag("AC-ROLE-01-10")
    void setCustomDataScopeWithTwoDeptsSucceeds() {
        String admin = loginWithPermissions("role_custom_scope", PERMISSION_DATA_SCOPE, PERMISSION_LIST);
        long roleId = seedRole("运营", "OPERATOR_SCOPE", 1, 4, 0); long deptA = seedDeptRow(1L, "部门A");
        long deptB = seedDeptRow(1L, "部门B"); HttpResult result = updateDataScope(admin, String.valueOf(roleId), body(
                "dataScopeType", "CUSTOM", "customDeptIds", List.of(String.valueOf(deptA), String.valueOf(deptB)),
                "version", 0), "IDEM-ROLE-012"); assertThat(result.status()).isEqualTo(200);
        JsonNode data = result.body().path("data"); assertThat(data.path("dataScopeType").asText()).isEqualTo("CUSTOM");
        assertThat(data.path("version").asInt()).isEqualTo(1); assertThat(data.path("customDeptIds").toString())
                .contains(String.valueOf(deptA)).contains(String.valueOf(deptB));
        JsonNode detail = getRoleDetail(admin, String.valueOf(roleId)).body().path("data");
        assertThat(detail.path("dataScopeType").asText()).isEqualTo("CUSTOM");
        assertThat(detail.path("customDeptIds").size()).isEqualTo(2);
        assertThat(detail.path("version").asInt()).isEqualTo(1);
    }
    @Test @Tag("AC-ROLE-01-11")
    void customDataScopeWithoutDeptRejected() {
        String admin = loginWithPermissions("role_scope_empty", PERMISSION_DATA_SCOPE, PERMISSION_LIST);
        long roleId = seedRole("运营", "OPERATOR_EMPTY", 1, 4, 0);
        HttpResult result = updateDataScope(admin, String.valueOf(roleId), body(
                "dataScopeType", "CUSTOM", "customDeptIds", List.of(), "version", 0), "IDEM-ROLE-013");
        assertApiError(result, 400, 130010, "自定义数据范围至少选择一个部门");
        JsonNode detail = getRoleDetail(admin, String.valueOf(roleId)).body().path("data");
        assertThat(detail.path("dataScopeType").asText()).isEqualTo("SELF");
        assertThat(detail.path("version").asInt()).isZero();
    }
    @Test @Tag("AC-ROLE-01-11")
    void customDataScopeWithMissingDeptRejected() {
        String admin = loginWithPermissions("role_scope_missing", PERMISSION_DATA_SCOPE, PERMISSION_LIST);
        long roleId = seedRole("运营", "OPERATOR_MISSING", 1, 4, 0);
        HttpResult result = updateDataScope(admin, String.valueOf(roleId), body(
                "dataScopeType", "CUSTOM", "customDeptIds", List.of("999999"), "version", 0), "IDEM-ROLE-014");
        assertApiError(result, 400, 130011, "自定义数据范围部门不存在");
        JsonNode detail = getRoleDetail(admin, String.valueOf(roleId)).body().path("data");
        assertThat(detail.path("dataScopeType").asText()).isEqualTo("SELF");
        assertThat(detail.path("version").asInt()).isZero();
    }
    @Test @Tag("AC-ROLE-01-12")
    void disableRoleRevokesAccessAndEnableRestores() {
        String admin = loginWithPermissions("role_status", PERMISSION_STATUS);
        long roleId = seedRole("运营", "OPERATOR_STATUS", 1, 4, 0);
        long menuId = seedMenuRow(0L, "用户管理", 2, "sys:test:query", 1);
        long buttonId = seedMenuRow(menuId, "新增用户", 3, "sys:test:write", 1); assignRoleMenu(roleId, menuId);
        assignRoleMenu(roleId, buttonId); String password = newTestPassword();
        long userId = createUserWithPassword("zhangsan_status", password); assignUserRole(userId, roleId);
        String token = loginAndGetToken("zhangsan_status", password);
        assertThat(requestJson("POST", "/v1/platform-probe/write", null, token, null).status()).isEqualTo(200);
        HttpResult disable = updateStatus(admin, String.valueOf(roleId),
                body("enableStatus", "DISABLED", "version", 0), "IDEM-ROLE-015A");
        assertThat(disable.status()).isEqualTo(200);
        assertThat(disable.body().path("data").path("enableStatus").asText()).isEqualTo("DISABLED");
        assertThat(disable.body().path("data").path("version").asInt()).isEqualTo(1);
        assertApiError(requestJson("POST", "/v1/platform-probe/write", null, token, null), 403, 100003, "无操作权限");
        HttpResult enable = updateStatus(admin, String.valueOf(roleId),
                body("enableStatus", "ENABLED", "version", 1), "IDEM-ROLE-015B");
        assertThat(enable.status()).isEqualTo(200);
        assertThat(enable.body().path("data").path("enableStatus").asText()).isEqualTo("ENABLED");
        assertThat(enable.body().path("data").path("version").asInt()).isEqualTo(2);
        assertThat(requestJson("POST", "/v1/platform-probe/write", null, token, null).status()).isEqualTo(200);
    }
    @Test
    @Tag("AC-ROLE-01-13")
    void deleteRoleWithUsersRejected() {
        String admin = loginWithPermissions("role_delete_users", PERMISSION_DELETE, PERMISSION_LIST);
        long roleId = seedRole("运营", "OPERATOR_USERS", 1, 4, 0);
        long userId = createUserWithPassword("user_role_count", newTestPassword()); assignUserRole(userId, roleId);
        HttpResult result = deleteRole(admin, String.valueOf(roleId), 0, "IDEM-ROLE-016");
        assertApiError(result, 409, 130008, "角色存在关联用户，不可删除");
        JsonNode detail = getRoleDetail(admin, String.valueOf(roleId)).body().path("data");
        assertThat(detail.path("roleId").asText()).isEqualTo(String.valueOf(roleId));
        assertThat(detail.path("userCount").asInt()).isGreaterThanOrEqualTo(1);
    }
    @Test @Tag("AC-ROLE-01-13")
    void disableOrDeleteBuiltinRoleRejected() {
        String admin = loginWithPermissions("role_builtin_protect", PERMISSION_STATUS, PERMISSION_DELETE,
                PERMISSION_LIST); long roleId = seedRole("超级管理员", "SUPER_ADMIN_PROTECT", 1, 1, 1);
        HttpResult disable = updateStatus(admin, String.valueOf(roleId),
                body("enableStatus", "DISABLED", "version", 0), "IDEM-ROLE-017A");
        HttpResult delete = deleteRole(admin, String.valueOf(roleId), 0, "IDEM-ROLE-017B");
        assertApiError(disable, 409, 130005, "内置角色不可停用"); assertApiError(delete, 409, 130006, "内置角色不可删除");
        JsonNode detail = getRoleDetail(admin, String.valueOf(roleId)).body().path("data");
        assertThat(detail.path("enableStatus").asText()).isEqualTo("ENABLED");
        assertThat(detail.path("version").asInt()).isZero();
    }
    @Test @Tag("AC-ROLE-01-14")
    void deleteRoleWithoutUsersSucceedsAndAudits() {
        String admin = loginWithPermissions("role_delete_ok", PERMISSION_DELETE, PERMISSION_LIST);
        long roleId = seedRole("运营", "OPERATOR_DELETE_OK", 1, 4, 0);
        HttpResult result = deleteRole(admin, String.valueOf(roleId), 0, "IDEM-ROLE-018");
        assertThat(result.status()).isEqualTo(200); assertThat(result.body().path("code").asInt()).isZero();
        assertThat(result.body().path("message").asText()).isEqualTo("success");
        assertThat(result.body().path("data").isNull()).isTrue(); HttpResult list = getRoles(admin, "pageSize=200");
        assertThat(list.body().path("data").path("list").toString()).doesNotContain("OPERATOR_DELETE_OK");
        assertThat(successAuditCount(roleId, OP_DELETE)).isEqualTo(1);
        List<Map<String, Object>> logs = operationLogs(roleId, OP_DELETE);
        assertThat(((Number) logs.get(0).get("module_type")).intValue()).isEqualTo(MODULE_ROLE);
    }
    @Test
    @Tag("AC-ROLE-01-15")
    void duplicateRoleNameOnCreateOrUpdateRejected() {
        String admin = loginWithPermissions("role_dup_name", PERMISSION_CREATE, PERMISSION_UPDATE, PERMISSION_LIST);
        seedRole("审计管理员", "AUDITOR_NAME", 1, 4, 0); long roleId = seedRole("运营", "OPERATOR_NAME", 1, 4, 0);
        HttpResult create = createRole(admin, createBody("审计管理员", "NEW_AUDITOR"), "IDEM-ROLE-019A");
        HttpResult update = updateRole(admin, String.valueOf(roleId), body(
                "roleName", "审计管理员", "roleCode", "OPERATOR_NAME", "remark", "原说明", "version", 0), "IDEM-ROLE-019B");
        assertApiError(create, 409, 130001, "角色名称已存在"); assertApiError(update, 409, 130001, "角色名称已存在");
        JsonNode detail = getRoleDetail(admin, String.valueOf(roleId)).body().path("data");
        assertThat(detail.path("roleName").asText()).isEqualTo("运营");
        assertThat(detail.path("version").asInt()).isZero();
    }
    @Test @Tag("AC-ROLE-01-16")
    void roleManagementOperationsForbiddenWithoutPermission() { String lisi = loginWithoutPermissions("lisi_forbidden");
        long roleId = seedRole("运营", "OPERATOR_FORBIDDEN", 1, 4, 0);
        long menuId = seedMenuRow(0L, "用户管理", 2, "sys:user:menu", 1); int before = activeRoleCount();
        HttpResult create = createRole(lisi, createBody("无权限角色", "FORBIDDEN_CREATE"), "IDEM-ROLE-020A");
        HttpResult assign = assignMenus(lisi, String.valueOf(roleId),
                body("menuIds", List.of(String.valueOf(menuId)), "version", 0), "IDEM-ROLE-020B");
        HttpResult delete = deleteRole(lisi, String.valueOf(roleId), 0, "IDEM-ROLE-020C");
        assertApiError(create, 403, 100003, "无操作权限"); assertApiError(assign, 403, 100003, "无操作权限");
        assertApiError(delete, 403, 100003, "无操作权限"); assertThat(activeRoleCount()).isEqualTo(before);
        assertThat(roleMenuIds(roleId)).isEmpty(); Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT role_name, version FROM role_info WHERE id = ?", roleId);
        assertThat(String.valueOf(row.get("role_name"))).isEqualTo("运营");
        assertThat(((Number) row.get("version")).intValue()).isZero();
    }
    @Test @Tag("AC-ROLE-01-10")
    void updateRoleDataScopeInvalidTypeRejected() {
        String admin = loginWithPermissions("role_scope_invalid", PERMISSION_DATA_SCOPE, PERMISSION_LIST);
        long roleId = seedRole("运营", "OPERATOR_INVALID_TYPE", 1, 4, 0);
        HttpResult result = updateDataScope(admin, String.valueOf(roleId), body(
                "dataScopeType", "GLOBAL", "customDeptIds", List.of(), "version", 0), "IDEM-ROLE-022");
        assertApiError(result, 400, 130012, "数据范围类型不合法");
        JsonNode detail = getRoleDetail(admin, String.valueOf(roleId)).body().path("data");
        assertThat(detail.path("dataScopeType").asText()).isEqualTo("SELF");
        assertThat(detail.path("version").asInt()).isZero();
    }
    @Test @Tag("AC-ROLE-01-10")
    void nonCustomDataScopeIgnoresCustomDeptIds() {
        String admin = loginWithPermissions("role_scope_dept", PERMISSION_DATA_SCOPE, PERMISSION_LIST);
        long roleId = seedRole("运营", "OPERATOR_DEPT_SCOPE", 1, 4, 0); long deptId = seedDeptRow(1L, "部门A");
        HttpResult result = updateDataScope(admin, String.valueOf(roleId), body(
                "dataScopeType", "DEPT", "customDeptIds", List.of(String.valueOf(deptId)), "version", 0),
                "IDEM-ROLE-023");
        assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().path("data").path("dataScopeType").asText()).isEqualTo("DEPT");
        assertThat(result.body().path("data").path("customDeptIds").size()).isZero();
        assertThat(result.body().path("data").path("version").asInt()).isEqualTo(1);
        JsonNode detail = getRoleDetail(admin, String.valueOf(roleId)).body().path("data");
        assertThat(detail.path("dataScopeType").asText()).isEqualTo("DEPT");
        assertThat(detail.path("customDeptIds").size()).isZero(); assertThat(roleDeptIds(roleId)).isEmpty();
    }
    @Test
    @Tag("AC-ROLE-01-02")
    void createRoleSameKeyReplayReturnsFirstResult() {
        String admin = loginWithPermissions("role_replay", PERMISSION_CREATE);
        Map<String, Object> request = createBody("测试角色024", "TEST_ROLE_024");
        HttpResult first = createRole(admin, request, "IDEM-ROLE-024");
        HttpResult replay = createRole(admin, request, "IDEM-ROLE-024");
        assertThat(first.status()).isEqualTo(200);
        assertSameResult(replay, first);
        assertThat(header(replay, "Idempotent-Replay")).isEqualTo("true");
        assertThat(first.body().path("data").path("version").asInt()).isZero();
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM role_info WHERE role_code = ? AND is_deleted = 0",
                Integer.class, "TEST_ROLE_024");
        assertThat(count).isEqualTo(1);
        String roleId = first.body().path("data").path("roleId").asText();
        assertThat(successAuditCount(Long.parseLong(roleId), OP_CREATE)).isEqualTo(1);
    }
    @Test @Tag("AC-ROLE-01-02")
    void createRoleSameKeyDifferentPayloadConflict() {
        String admin = loginWithPermissions("role_replay_diff", PERMISSION_CREATE);
        HttpResult first = createRole(admin, createBody("测试角色025", "TEST_ROLE_025"), "IDEM-ROLE-025");
        HttpResult second = createRole(admin, createBody("测试角色025改", "TEST_ROLE_025"), "IDEM-ROLE-025");
        assertThat(first.status()).isEqualTo(200); assertApiError(second, 409, 100006, "幂等键对应的请求参数不一致");
        assertThat(header(second, "Idempotent-Replay")).isNotEqualTo("true");
        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT role_name FROM role_info WHERE role_code = ? AND is_deleted = 0", "TEST_ROLE_025");
        assertThat(String.valueOf(row.get("role_name"))).isEqualTo("测试角色025");
    }
    @Test @Tag("AC-ROLE-01-02")
    void createRoleCrossUserSameKeyConflict() {
        String admin1 = loginWithPermissions("role_replay_u1", PERMISSION_CREATE);
        String admin2 = loginWithPermissions("role_replay_u2", PERMISSION_CREATE);
        HttpResult first = createRole(admin1, createBody("测试角色026", "TEST_ROLE_026"), "IDEM-ROLE-026");
        HttpResult second = createRole(admin2, createBody("测试角色026B", "TEST_ROLE_026B"), "IDEM-ROLE-026");
        assertThat(first.status()).isEqualTo(200); assertApiError(second, 409, 100006, "幂等键对应的请求参数不一致");
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM role_info WHERE role_code = ? AND is_deleted = 0",
                Integer.class, "TEST_ROLE_026B");
        assertThat(count).isZero();
    }
    @Test @Tag("AC-ROLE-01-04")
    void roleWriteStaleVersionConflict() {
        String admin = loginWithPermissions("role_stale", PERMISSION_UPDATE, PERMISSION_STATUS,
                PERMISSION_DELETE, PERMISSION_LIST);
        long roleId = seedRole("运营", "OPERATOR_STALE", 1, 4, 0);
        jdbcTemplate.update("UPDATE role_info SET version = 3 WHERE id = ?", roleId);
        HttpResult update = updateRole(admin, String.valueOf(roleId), body(
                "roleName", "新名称", "roleCode", "OPERATOR_STALE", "remark", "新说明", "version", 2), "IDEM-ROLE-027A");
        HttpResult status = updateStatus(admin, String.valueOf(roleId),
                body("enableStatus", "DISABLED", "version", 2), "IDEM-ROLE-027B");
        HttpResult delete = deleteRole(admin, String.valueOf(roleId), 2, "IDEM-ROLE-027C");
        assertApiError(update, 409, 100005, "资源状态冲突"); assertApiError(status, 409, 100005, "资源状态冲突");
        assertApiError(delete, 409, 100005, "资源状态冲突");
        JsonNode detail = getRoleDetail(admin, String.valueOf(roleId)).body().path("data");
        assertThat(detail.path("version").asInt()).isEqualTo(3);
        assertThat(detail.path("enableStatus").asText()).isEqualTo("ENABLED");
        assertThat(detail.path("roleName").asText()).isEqualTo("运营");
    }
    @Test @Tag("AC-ROLE-01-02")
    void createRoleMissingIdempotencyKeyRejected() {
        String admin = loginWithPermissions("role_no_key", PERMISSION_CREATE);
        int before = activeRoleCount();
        HttpResult result = createRole(admin, createBody("无键角色", "TEST_ROLE_028"), null);
        assertApiError(result, 400, 100001, "请求参数不合法"); assertThat(activeRoleCount()).isEqualTo(before);
    }
    @Test
    @Tag("AC-ROLE-01-13")
    void roleUserCountAndDeleteGuardViaInternalUserApi() {
        String admin = loginWithPermissions("role_user_count", PERMISSION_LIST, PERMISSION_DELETE);
        long roleId = seedRole("运营", "OPERATOR_USER_COUNT", 1, 4, 0);
        long userId = createUserWithPassword("user_count_guard", newTestPassword());
        assignUserRole(userId, roleId);
        HttpResult detailBefore = getRoleDetail(admin, String.valueOf(roleId));
        assertThat(detailBefore.body().path("data").path("userCount").asInt()).isEqualTo(1);
        HttpResult delete = deleteRole(admin, String.valueOf(roleId), 0, "IDEM-ROLE-029");
        assertApiError(delete, 409, 130008, "角色存在关联用户，不可删除");
        HttpResult detailAfter = getRoleDetail(admin, String.valueOf(roleId));
        assertThat(detailAfter.body().path("data").path("userCount").asInt()).isEqualTo(1);
    }
    @Test
    @Tag("AC-ROLE-01-02")
    void roleWriteEndpointsIdempotencyMatrix() {
        String admin1 = loginWithPermissions("role_matrix_1", PERMISSION_CREATE, PERMISSION_UPDATE,
                PERMISSION_ASSIGN, PERMISSION_DATA_SCOPE, PERMISSION_STATUS, PERMISSION_DELETE);
        String admin2 = loginWithPermissions("role_matrix_2", PERMISSION_CREATE, PERMISSION_UPDATE,
                PERMISSION_ASSIGN, PERMISSION_DATA_SCOPE, PERMISSION_STATUS, PERMISSION_DELETE);
        long menuId = seedMenuRow(0L, "矩阵菜单", 2, "sys:matrix:menu", 1);
        assertMatrixCreate(admin1, admin2);
        assertMatrixUpdate(admin1, admin2);
        assertMatrixAssign(admin1, admin2, menuId);
        assertMatrixDataScope(admin1, admin2);
        assertMatrixStatus(admin1, admin2);
        assertMatrixDelete(admin1, admin2);
    }
    @Test
    @Tag("AC-ROLE-01-08")
    void assignDirectoryOrMissingMenuRejected() {
        String admin = loginWithPermissions("role_assign_missing", PERMISSION_ASSIGN, PERMISSION_LIST);
        long roleId = seedRole("运营", "OPERATOR_MISSING_MENU", 1, 4, 0);
        long baseMenu = seedMenuRow(0L, "基础菜单", 2, "sys:base:menu", 1);
        long directory = seedMenuRow(0L, "系统目录", 1, null, 1);
        assignRoleMenu(roleId, baseMenu);
        HttpResult dirResult = assignMenus(admin, String.valueOf(roleId), body(
                "menuIds", List.of(String.valueOf(baseMenu), String.valueOf(directory)), "version", 0),
                "IDEM-ROLE-010C");
        HttpResult missingResult = assignMenus(admin, String.valueOf(roleId), body(
                "menuIds", List.of(String.valueOf(baseMenu), "999999"), "version", 0), "IDEM-ROLE-010D");
        assertApiError(dirResult, 400, 130009, "仅可分配生效状态的权限项");
        assertApiError(missingResult, 400, 130009, "仅可分配生效状态的权限项");
        JsonNode detail = getRoleDetail(admin, String.valueOf(roleId)).body().path("data");
        assertThat(detail.path("permissionItems").size()).isEqualTo(1);
        assertThat(detail.path("permissionItems").get(0).path("menuId").asText())
                .isEqualTo(String.valueOf(baseMenu));
        assertThat(detail.path("version").asInt()).isZero();
    }
    @Test
    @Tag("AC-ROLE-01-03")
    void failedRoleWritesRecordFailureAudit() {
        String admin = loginWithPermissions("role_audit_fail", PERMISSION_CREATE, PERMISSION_ASSIGN);
        seedRole("已有审计", "AUDITOR_FAIL", 1, 4, 0);
        HttpResult duplicate = createRole(admin, createBody("新角色失败", "AUDITOR_FAIL"), "IDEM-ROLE-031A");
        assertApiError(duplicate, 409, 130002, "角色编码已存在");
        long roleId = seedRole("运营失败审计", "OPERATOR_FAIL_AUDIT", 1, 4, 0);
        HttpResult badMenu = assignMenus(admin, String.valueOf(roleId),
                body("menuIds", List.of("999999"), "version", 0), "IDEM-ROLE-031B");
        assertApiError(badMenu, 400, 130009, "仅可分配生效状态的权限项");
        List<Map<String, Object>> logs = jdbcTemplate.queryForList(
                "SELECT module_type, operation_type, target_type, target_id, result_status, failure_reason, "
                        + "operator_account, source_ip FROM audit_operation_log WHERE module_type = ? "
                        + "AND target_type = ? AND result_status = ? AND operator_account = ? ORDER BY id",
                MODULE_ROLE, TARGET_ROLE, RESULT_FAILURE, "role_audit_fail");
        assertThat(logs).hasSizeGreaterThanOrEqualTo(2);
        assertThat(logs).anySatisfy(row -> {
            assertThat(((Number) row.get("operation_type")).intValue()).isEqualTo(OP_CREATE);
            assertThat(String.valueOf(row.get("failure_reason"))).contains("角色编码已存在");
            assertThat(String.valueOf(row.get("source_ip"))).isNotBlank();
        });
        assertThat(logs).anySatisfy(row -> {
            assertThat(((Number) row.get("operation_type")).intValue()).isEqualTo(OP_ASSIGN);
            assertThat(String.valueOf(row.get("target_id"))).isEqualTo(String.valueOf(roleId));
            assertThat(String.valueOf(row.get("failure_reason"))).contains("仅可分配生效状态的权限项");
        });
    }
}
