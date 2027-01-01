package com.riccon.rbac.role;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.support.GeneratedKeyHolder;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import tools.jackson.databind.JsonNode;

/**
 * 权限实时校验、权限集合、数据范围与可见菜单接口集成测试（TC-ROLE-02-002/007/008/009/010/011/012/013/014/015/016/019/020/023/024/025）；
 * 继承 AbstractAuthorizationEnforcementIT 执行用户/菜单受保护操作联动与内置超级管理员数据范围用例（TC-ROLE-02-001/003/004/005/006/021）。
 */
class AuthorizationApiIT extends AbstractAuthorizationEnforcementIT {

    private static final String METRIC = "riccon_rbac_permission_denied_total";

    @Autowired
    private MeterRegistry meterRegistry;

    @Tag("AC-ROLE-02-02")
    @Test
    void unauthenticatedProtectedOperationRejected() {
        assertApiError(requestJson("GET", "/v1/users", null, null, null), 401, 100002, "未认证或凭证已过期");
        assertApiError(getPermissions(null), 401, 100002, "未认证或凭证已过期");
        assertApiError(requestJson("GET", "/v1/users", null, "invalid-token", null), 401, 100002, "未认证或凭证已过期");
    }

    @Tag("AC-ROLE-02-06")
    @Test
    void menuDisabledRevokesProtectedOperationWithoutRelogin() {
        long menuId = seedMenuRow(0L, "角色管理菜单", 2, "sys:role:list", 1, 1);
        TestUser user = seedUser("authz_menu_user", 1L);
        long roleId = seedRole("授权菜单角色", "AUTHZ_MENU_ROLE", 1, 4, 0);
        assignRoleMenu(roleId, menuId);
        assignUserRole(user.userId(), roleId);
        String userToken = token(user);
        assertOk(get("/v1/roles", userToken));

        String admin = loginWithPermissions("authz_menu_admin", "sys:menu:status");
        assertOk(update("/v1/menus/" + menuId + "/status", admin, "AUTHZ-MENU-DISABLE-1", "DISABLED", 0));

        assertApiError(get("/v1/roles", userToken), 403, 100003, "无操作权限");
        assertApiError(checkPermission(userToken, "sys:role:list"), 403, 100003, "无操作权限");
    }

    @Tag("AC-ROLE-02-07")
    @Test
    void currentPermissionsUnionFiltersDisabledRoleButtonMenuAndDedupes() {
        long userMenu = seedMenuRow(0L, "用户管理", 2, "sys:user:list", 1, 1);
        long roleMenu = seedMenuRow(0L, "角色管理", 2, "sys:role:list", 1, 2);
        long menuMenu = seedMenuRow(0L, "菜单管理", 2, "sys:menu:list", 1, 3);
        long disabledMenu = seedMenuRow(0L, "停用菜单", 2, "sys:disabled:list", 2, 4);
        long buttonUnderDisabled = seedMenuRow(disabledMenu, "停用菜单下按钮", 3, "sys:disabled:child", 1, 1);
        long disabledButton = seedMenuRow(userMenu, "停用按钮", 3, "sys:user:delete", 2, 1);
        long configMenu = seedMenuRow(0L, "配置管理", 2, "sys:config:list", 1, 5);

        long roleA = seedRole("角色A", "AUTHZ_PERM_A", 1, 4, 0);
        long roleB = seedRole("角色B", "AUTHZ_PERM_B", 1, 4, 0);
        long roleC = seedRole("停用角色C", "AUTHZ_PERM_C", 2, 4, 0);
        assignRoleMenu(roleA, userMenu);
        assignRoleMenu(roleA, buttonUnderDisabled);
        assignRoleMenu(roleA, menuMenu);
        assignRoleMenu(roleB, roleMenu);
        assignRoleMenu(roleB, disabledButton);
        assignRoleMenu(roleB, menuMenu);
        assignRoleMenu(roleC, configMenu);
        TestUser user = seedUser("authz_perm_user", 1L);
        assignUserRole(user.userId(), roleA);
        assignUserRole(user.userId(), roleB);
        assignUserRole(user.userId(), roleC);

        HttpResult result = getPermissions(token(user));
        assertOk(result);
        List<String> codes = strings(data(result).path("permissionCodes"));
        assertThat(codes).containsExactlyInAnyOrder("sys:user:list", "sys:role:list", "sys:menu:list");
        assertThat(codes).hasSize(3).doesNotContain("sys:disabled:list", "sys:disabled:child", "sys:user:delete", "sys:config:list");

        jdbcTemplate.update(
                "UPDATE role_menu SET is_deleted = 1, delete_token = id WHERE menu_id = ? AND is_deleted = 0", menuMenu);
        HttpResult revoked = getPermissions(token(user));
        assertOk(revoked);
        assertThat(strings(data(revoked).path("permissionCodes")))
                .containsExactlyInAnyOrder("sys:user:list", "sys:role:list");
    }

    @Tag("AC-ROLE-02-08")
    @Test
    void superAdminPermissionsIncludeAllEffectiveNodesOnly() {
        long directory = seedMenuRow(0L, "系统管理目录", 1, null, 1, 1);
        seedMenuRow(directory, "用户管理", 2, "sys:user:list", 1, 1);
        seedMenuRow(directory, "新增用户", 3, "sys:user:create", 1, 2);
        long disabledMenu = seedMenuRow(0L, "停用菜单", 2, "sys:disabled:list", 2, 2);
        seedMenuRow(disabledMenu, "停用菜单下按钮", 3, "sys:disabled:child", 1, 1);
        long roleMenu = seedMenuRow(0L, "角色管理", 2, "sys:role:list", 1, 3);
        seedMenuRow(0L, "停用按钮", 3, "sys:user:delete", 2, 4);
        seedMenuRow(0L, "空目录", 1, null, 1, 5);

        TestUser admin = seedUser("authz_super_perm", 1L);
        long builtinRole = seedRole("内置超管", "AUTHZ_SUPER_ROLE", 1, 4, 1);
        assignUserRole(admin.userId(), builtinRole);
        String t = token(admin);
        HttpResult result = getPermissions(t);

        assertOk(result);
        assertThat(strings(data(result).path("permissionCodes")))
                .containsExactlyInAnyOrder("sys:user:list", "sys:user:create", "sys:role:list");
        HttpResult menus = getMenus(t);
        assertOk(menus);
        JsonNode roots = data(menus).path("menus");
        assertThat(roots.size()).isEqualTo(2);
        assertThat(roots.get(0).path("menuId").asText()).isEqualTo(String.valueOf(directory));
        assertThat(roots.get(0).path("children").size()).isEqualTo(2);
        assertThat(roots.get(1).path("menuId").asText()).isEqualTo(String.valueOf(roleMenu));
        HttpResult check = checkPermission(t, "sys:role:list");
        assertOk(check);
        assertThat(data(check).path("allowed").asBoolean()).isTrue();
    }

    @Tag("AC-ROLE-02-09")
    @Test
    void deptAndSelfScopesMergeToDeptScope() {
        long deptD = seedDeptRow(1L, "部门D");
        TestUser user = seedUser("authz_scope_user", deptD);
        long roleA = seedRole("本部门", "AUTHZ_SCOPE_DEPT", 1, 3, 0);
        long roleB = seedRole("仅本人", "AUTHZ_SCOPE_SELF", 1, 4, 0);
        assignUserRole(user.userId(), roleA);
        assignUserRole(user.userId(), roleB);
        String t = token(user);

        HttpResult scope = getDataScope(t);
        assertOk(scope);
        JsonNode data = data(scope);
        assertThat(data.path("all").asBoolean()).isFalse();
        assertThat(data.path("includeSelf").asBoolean()).isFalse();
        assertThat(strings(data.path("deptIds"))).containsExactly(String.valueOf(deptD));
        assertThat(check(t, deptD, user.userId()).body().path("data").path("allowed").asBoolean()).isTrue();
        assertThat(check(t, deptD, 999999L).body().path("data").path("allowed").asBoolean()).isTrue();
    }

    @Tag("AC-ROLE-02-10")
    @Test
    void anyAllScopeRoleYieldsAllScope() {
        TestUser user = seedUser("authz_all_user", 1L);
        long roleA = seedRole("全部范围", "AUTHZ_SCOPE_ALL", 1, 1, 0);
        long roleB = seedRole("仅本人", "AUTHZ_SCOPE_ALL_SELF", 1, 4, 0);
        assignUserRole(user.userId(), roleA);
        assignUserRole(user.userId(), roleB);
        String t = token(user);

        HttpResult scope = getDataScope(t);
        assertOk(scope);
        JsonNode data = data(scope);
        assertThat(data.path("all").asBoolean()).isTrue();
        assertThat(data.path("includeSelf").asBoolean()).isTrue();
        assertThat(data.path("deptIds").isArray()).isTrue();
        assertThat(data.path("deptIds")).isEmpty();
        assertAllowed(check(t, 999L, 888L), true);
        assertAllowed(check(t, 0L, 0L), false);
    }

    @Tag("AC-ROLE-02-11")
    @Test
    void customAndDeptChildrenScopesUnionDedupes() {
        long deptD = seedDeptRow(1L, "部门D");
        long deptD1 = seedDeptRow(deptD, "部门D1");
        long deptD2 = seedDeptRow(deptD, "部门D2");
        long deptA = seedDeptRow(1L, "部门A");
        long deptB = seedDeptRow(1L, "部门B");
        TestUser user = seedUser("authz_union_user", deptD);
        long roleA = seedRole("自定义范围", "AUTHZ_SCOPE_CUSTOM", 1, 5, 0);
        insertCustomDepts(roleA, deptA, deptB, deptD1);
        long roleB = seedRole("部门子树", "AUTHZ_SCOPE_CHILDREN", 1, 2, 0);
        assignUserRole(user.userId(), roleA);
        assignUserRole(user.userId(), roleB);

        HttpResult scope = getDataScope(token(user));
        assertOk(scope);
        List<String> ids = strings(data(scope).path("deptIds"));
        assertThat(ids).containsExactlyInAnyOrder(
                String.valueOf(deptA), String.valueOf(deptB), String.valueOf(deptD),
                String.valueOf(deptD1), String.valueOf(deptD2));
        assertThat(ids).hasSize(5);
        assertThat(data(scope).path("all").asBoolean()).isFalse();
        assertThat(data(scope).path("includeSelf").asBoolean()).isFalse();
    }

    @Tag("AC-ROLE-02-12")
    @Test
    void onlyRoleDisabledYieldsEmptyScopeAndDeniedCheck() {
        long deptD = seedDeptRow(1L, "部门D");
        TestUser user = seedUser("authz_disable_scope", deptD);
        long roleId = seedRole("唯一角色", "AUTHZ_ONLY_DISABLED", 1, 3, 0);
        assignUserRole(user.userId(), roleId);
        String admin = loginWithPermissions("authz_disable_admin", "sys:role:status");
        assertOk(update("/v1/roles/" + roleId + "/status", admin, "AUTHZ-ROLE-DISABLE-1", "DISABLED", 0));

        HttpResult scope = getDataScope(token(user));
        assertOk(scope);
        assertThat(data(scope).path("all").asBoolean()).isFalse();
        assertThat(data(scope).path("includeSelf").asBoolean()).isFalse();
        assertThat(data(scope).path("deptIds")).isEmpty();
        assertAllowed(check(token(user), deptD, user.userId()), false);
    }

    @Tag("AC-ROLE-02-13")
    @Test
    void deptChildrenScopeAllowsChildDeniesUnrelated() {
        long deptD = seedDeptRow(1L, "部门D");
        long deptD1 = seedDeptRow(deptD, "部门D1");
        long unrelated = seedDeptRow(1L, "无关部门");
        TestUser user = seedUser("authz_children_user", deptD);
        long roleId = seedRole("部门及子部门", "AUTHZ_SCOPE_CHILD", 1, 2, 0);
        assignUserRole(user.userId(), roleId);
        String t = token(user);

        assertAllowed(check(t, deptD1, 0L), true);
        assertAllowed(check(t, unrelated, 0L), false);
    }

    @Tag("AC-ROLE-02-14")
    @Test
    void selfScopeAllowsCurrentUserDeniesSameDeptPeer() {
        long deptD = seedDeptRow(1L, "部门D");
        TestUser user = seedUser("authz_self_user", deptD);
        TestUser peer = seedUser("authz_self_peer", deptD);
        long roleId = seedRole("仅本人", "AUTHZ_SCOPE_SELF_ONLY", 1, 4, 0);
        assignUserRole(user.userId(), roleId);
        String t = token(user);

        assertAllowed(check(t, 0L, user.userId()), true);
        assertAllowed(check(t, deptD, peer.userId()), false);
    }

    @Tag("AC-ROLE-02-15")
    @Test
    void allScopeAllowsAnyValidDepartmentAndUser() {
        long deptX = seedDeptRow(1L, "任意部门");
        TestUser user = seedUser("authz_any_all_user", 1L);
        TestUser other = seedUser("authz_any_all_other", deptX);
        long roleId = seedRole("全部", "AUTHZ_SCOPE_ALL_ONLY", 1, 1, 0);
        assignUserRole(user.userId(), roleId);
        String t = token(user);

        assertAllowed(check(t, 999L, 888L), true);
        assertAllowed(check(t, deptX, other.userId()), true);
    }

    @Tag("AC-ROLE-02-02")
    @Test
    void authzEndpointsValidateParametersAndDefaultDenyUnknownPermission() {
        TestUser user = seedUser("authz_param_user", 1L);
        String t = token(user);
        assertApiError(checkPermission(t, ""), 400, 100001, "请求参数不合法");
        assertApiError(get("/v1/authz/permission-check", t), 400, 100001, "请求参数不合法");
        assertApiError(checkPermission(t, "x".repeat(101)), 400, 100001, "请求参数不合法");
        assertApiError(get("/v1/authz/data-scope/check?ownerDeptId=abc&ownerUserId=0", t), 400, 100001, "请求参数不合法");
        assertApiError(get("/v1/authz/data-scope/check?ownerDeptId=01&ownerUserId=0", t), 400, 100001, "请求参数不合法");
        assertApiError(get("/v1/authz/data-scope/check?ownerDeptId=1", t), 400, 100001, "请求参数不合法");
        assertApiError(checkPermission(t, "sys:not-assigned:list"), 403, 100003, "无操作权限");
        HttpResult menus = getMenus(t);
        assertOk(menus);
        assertThat(data(menus).path("menus").isArray()).isTrue();
        assertThat(data(menus).path("menus")).isEmpty();
    }

    @Tag("AC-ROLE-02-19")
    @Test
    void customScopeAllowsOnlySelectedDeptNotChildren() {
        long deptA = seedDeptRow(1L, "部门A");
        long deptA1 = seedDeptRow(deptA, "部门A1");
        long unrelated = seedDeptRow(1L, "无关部门X");
        TestUser user = seedUser("authz_custom_only", 1L);
        long roleId = seedRole("自定义仅A", "AUTHZ_SCOPE_CUSTOM_A", 1, 5, 0);
        insertCustomDepts(roleId, deptA);
        assignUserRole(user.userId(), roleId);
        String t = token(user);

        assertAllowed(check(t, deptA, 0L), true);
        assertAllowed(check(t, deptA1, 0L), false);
        assertAllowed(check(t, unrelated, 0L), false);
    }

    @Tag("AC-ROLE-02-21")
    @Test
    void deptScopeAllowsOwnDeptOnlyDeniesChildAndOther() {
        long deptD = seedDeptRow(1L, "部门D");
        long deptD1 = seedDeptRow(deptD, "部门D1");
        long deptX = seedDeptRow(1L, "其他部门X");
        TestUser user = seedUser("authz_dept_only", deptD);
        long roleId = seedRole("本部门", "AUTHZ_SCOPE_DEPT_ONLY", 1, 3, 0);
        assignUserRole(user.userId(), roleId);
        String t = token(user);

        assertAllowed(check(t, deptD, 0L), true);
        assertAllowed(check(t, deptD1, 0L), false);
        assertAllowed(check(t, deptX, 0L), false);
    }

    @Tag("AC-ROLE-02-07")
    @Test
    void onlyRoleDisabledYieldsEmptyPermissionSet() {
        long menuId = seedMenuRow(0L, "用户管理", 2, "sys:user:list", 1, 1);
        TestUser user = seedUser("authz_disable_perm", 1L);
        long roleId = seedRole("唯一角色", "AUTHZ_PERM_DISABLED", 1, 4, 0);
        assignRoleMenu(roleId, menuId);
        assignUserRole(user.userId(), roleId);
        String admin = loginWithPermissions("authz_disable_perm_admin", "sys:role:status");
        assertOk(update("/v1/roles/" + roleId + "/status", admin, "AUTHZ-ROLE-DISABLE-2", "DISABLED", 0));

        HttpResult result = getPermissions(token(user));
        assertOk(result);
        assertThat(data(result).path("permissionCodes").isArray()).isTrue();
        assertThat(data(result).path("permissionCodes")).isEmpty();
    }

    @Tag("AC-ROLE-02-07")
    @Test
    void permissionsMenusCheckAndDataScopeConsistent() {
        long deptD = seedDeptRow(1L, "部门D");
        long deptD1 = seedDeptRow(deptD, "部门D1");
        long deptX = seedDeptRow(1L, "无关部门X");
        long directory = seedMenuRow(0L, "系统目录", 1, null, 1, 1);
        long userMenu = seedMenuRow(directory, "用户管理", 2, "sys:user:list", 1, 1);
        seedMenuRow(userMenu, "新增用户", 3, "sys:user:create", 1, 1);
        long roleMenu = seedMenuRow(directory, "角色管理", 2, "sys:role:list", 1, 2);
        TestUser user = seedUser("authz_consistency", deptD);
        long roleId = seedRole("一致性角色", "AUTHZ_CONSISTENCY_ROLE", 1, 2, 0);
        long buttonId = jdbcTemplate.queryForObject(
                "SELECT id FROM menu_node WHERE permission_code = ? AND is_deleted = 0", Long.class, "sys:user:create");
        assignRoleMenu(roleId, userMenu);
        assignRoleMenu(roleId, buttonId);
        assignRoleMenu(roleId, roleMenu);
        assignUserRole(user.userId(), roleId);
        String t = token(user);

        HttpResult permissions = getPermissions(t);
        assertOk(permissions);
        List<String> codes = strings(data(permissions).path("permissionCodes"));
        assertThat(codes).containsExactlyInAnyOrder("sys:user:list", "sys:user:create", "sys:role:list");
        assertThat(codes).hasSize(3);
        for (String code : codes) {
            HttpResult check = checkPermission(t, code);
            assertOk(check);
            assertThat(data(check).path("permissionCode").asText()).isEqualTo(code);
            assertThat(data(check).path("allowed").asBoolean()).isTrue();
        }
        HttpResult menus = getMenus(t);
        assertOk(menus);
        JsonNode roots = data(menus).path("menus");
        assertThat(roots.isArray()).isTrue();
        assertThat(roots).isNotEmpty();
        assertThat(roots.get(0).path("menuId").asText()).isEqualTo(String.valueOf(directory));
        assertThat(roots.get(0).path("permissionCode").isNull()).isTrue();
        assertThat(roots.get(0).path("children").size()).isEqualTo(2);
        assertThat(roots.get(0).path("children").get(0).path("menuId").asText()).isEqualTo(String.valueOf(userMenu));
        HttpResult scope = getDataScope(t);
        assertOk(scope);
        assertThat(data(scope).path("deptIds")).hasSize(2);
        assertAllowed(check(t, deptD, 0L), true);
        assertAllowed(check(t, deptD1, 0L), true);
        assertAllowed(check(t, deptX, 0L), false);
    }

    @Tag("AC-ROLE-02-07")
    @Test
    void menusFilterDisabledNodesKeepAncestorsAndSortSiblings() {
        long directory = seedMenuRow(0L, "系统目录", 1, null, 1, 1);
        seedMenuRow(0L, "空目录", 1, null, 1, 2);
        long menuSecond = seedMenuRow(directory, "第二菜单", 2, "sys:second:list", 1, 2);
        long menuFirst = seedMenuRow(directory, "第一菜单", 2, "sys:first:list", 1, 1);
        long disabledMenu = seedMenuRow(directory, "停用菜单", 2, "sys:off:list", 2, 3);
        TestUser user = seedUser("authz_menu_tree", 1L);
        long roleId = seedRole("菜单树角色", "AUTHZ_MENU_TREE_ROLE", 1, 4, 0);
        assignRoleMenu(roleId, menuSecond);
        assignRoleMenu(roleId, disabledMenu);
        assignRoleMenu(roleId, menuFirst);
        assignUserRole(user.userId(), roleId);

        HttpResult result = getMenus(token(user));
        assertOk(result);
        JsonNode roots = data(result).path("menus");
        assertThat(roots.size()).isEqualTo(1);
        JsonNode root = roots.get(0);
        assertThat(root.path("menuId").asText()).isEqualTo(String.valueOf(directory));
        assertThat(root.path("children").size()).isEqualTo(2);
        assertThat(root.path("children").get(0).path("menuId").asText()).isEqualTo(String.valueOf(menuFirst));
        assertThat(root.path("children").get(1).path("menuId").asText()).isEqualTo(String.valueOf(menuSecond));
        assertThat(root.path("children").get(0).path("enableStatus").asText()).isEqualTo("ENABLED");
        assertThat(root.path("children").get(0).path("createTime").asText()).endsWith("+08:00");
    }

    @Tag("AC-ROLE-02-06")
    @Test
    void permissionDeniedIncrementsMetric() {
        TestUser user = seedUser("authz_metric_user", 1L);
        String t = token(user);
        Counter existing = meterRegistry.find(METRIC).counter();
        double before = existing == null ? 0.0d : existing.count();

        assertApiError(get("/v1/roles", t), 403, 100003, "无操作权限");
        assertApiError(checkPermission(t, "sys:role:list"), 403, 100003, "无操作权限");

        Counter after = meterRegistry.find(METRIC).counter();
        assertThat(after).isNotNull();
        assertThat(after.count()).isEqualTo(before + 2.0d);
    }

    @Tag("AC-ROLE-02-10")
    @Test
    void builtinRoleAlwaysResolvesAllDataScopeAndValidCheckAllows() {
        TestUser admin = seedUser("authz_builtin_scope", 1L);
        long builtinRole = seedRole("内置超管范围", "AUTHZ_BUILTIN_SCOPE", 1, 4, 1);
        assignUserRole(admin.userId(), builtinRole);
        String t = token(admin);
        HttpResult scopeResult = getDataScope(t);
        assertOk(scopeResult);
        JsonNode scope = data(scopeResult);
        assertThat(scope.path("all").asBoolean()).isTrue();
        assertThat(scope.path("includeSelf").asBoolean()).isTrue();
        assertThat(scope.path("deptIds")).isEmpty();
        assertAllowed(check(t, 900001L, 900002L), true);
        assertAllowed(check(t, 0L, 0L), false);
    }

    private TestUser seedUser(String login, long deptId) {
        String password = newTestPassword();
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO user_account (login_account, real_name, dept_id, enable_status, is_initial_admin) "
                            + "VALUES (?, ?, ?, 1, 0)",
                    Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, login);
            statement.setString(2, login + "_NAME");
            statement.setLong(3, deptId);
            return statement;
        }, keyHolder);
        long userId = keyHolder.getKey().longValue();
        jdbcTemplate.update(
                "INSERT INTO auth_credential (user_id, password_hash, password_changed_time, failed_attempt_count, "
                        + "is_password_change_required) VALUES (?, ?, ?, 0, 0)",
                userId, passwordEncoder.encode(password), nowLocal());
        return new TestUser(userId, login, password);
    }
    private String token(TestUser user) { return loginAndGetToken(user.loginAccount(), user.password()); }
    private void insertCustomDepts(long roleId, long... deptIds) {
        for (long deptId : deptIds) {
            jdbcTemplate.update("INSERT INTO role_data_scope_dept (role_id, dept_id) VALUES (?, ?)", roleId, deptId);
        }
    }
    private HttpResult update(String path, String token, String key, String status, int version) {
        return requestJson("PUT", path, body("enableStatus", status, "version", version), token, idempotencyHeaders(key));
    }
    private HttpResult get(String path, String token) { return requestJson("GET", path, null, token, null); }
    private HttpResult getPermissions(String token) { return get("/v1/authz/permissions", token); }
    private HttpResult getDataScope(String token) { return get("/v1/authz/data-scope", token); }
    private HttpResult getMenus(String token) { return get("/v1/authz/menus", token); }
    private HttpResult check(String token, long dept, long user) {
        return get("/v1/authz/data-scope/check?ownerDeptId=" + dept + "&ownerUserId=" + user, token);
    }
    private HttpResult checkPermission(String token, String code) {
        return get("/v1/authz/permission-check?permissionCode=" + code, token);
    }
    private void assertOk(HttpResult result) {
        assertThat(result.status()).as("HTTP 状态 body=%s", result.rawBody()).isEqualTo(200);
        assertThat(result.body().path("code").asInt()).as("业务码 body=%s", result.rawBody()).isZero();
        assertThat(result.body().path("message").asText()).isEqualTo("success");
    }
    private void assertAllowed(HttpResult result, boolean expected) {
        assertOk(result);
        JsonNode data = result.body().path("data");
        assertThat(data.path("allowed").asBoolean()).as("allowed body=%s", result.rawBody()).isEqualTo(expected);
    }
    private JsonNode data(HttpResult result) { return result.body().path("data"); }
    private List<String> strings(JsonNode array) {
        List<String> values = new ArrayList<>();
        array.forEach(node -> values.add(node.asText()));
        return values;
    }
    private record TestUser(long userId, String loginAccount, String password) {
    }
}
