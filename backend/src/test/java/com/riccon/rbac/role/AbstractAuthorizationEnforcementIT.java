package com.riccon.rbac.role;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.riccon.rbac.role.application.permission.PermissionDeniedMetrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import tools.jackson.databind.JsonNode;

/**
 * 受保护用户/菜单操作权限联动集成测试基类：覆盖 AC-ROLE-02-01/03/04/05 与 AC-ROLE-02-20 数据范围判定。
 * 由 AuthorizationApiIT 继承执行，测试报告类名保持 com.riccon.rbac.role.AuthorizationApiIT。
 */
abstract class AbstractAuthorizationEnforcementIT extends AbstractRoleIntegrationTest {

    @Autowired
    private MeterRegistry meterRegistry;

    @Tag("AC-ROLE-02-01")
    @Test
    void userWithQueryPermissionCanListUsersAndPassPermissionCheck() {
        long menuId = seedMenuRow(0L, "用户管理菜单", 2, "sys:user:list", 1, 1);
        long roleId = seedRole("用户查询角色", "AUTHZ_ENF_QUERY_ROLE", 1, 4, 0);
        assignRoleMenu(roleId, menuId);
        TestUser user = seedNormalUser("authz_enf_zhangsan", 1L);
        assignUserRole(user.userId(), roleId);
        String token = token(user);

        HttpResult list = requestJson("GET", "/v1/users", null, token, null);
        assertOk(list);
        assertThat(list.body().path("data").path("list").isArray()).isTrue();

        HttpResult check = requestJson(
                "GET", "/v1/authz/permission-check?permissionCode=sys:user:list", null, token, null);
        assertOk(check);
        JsonNode checkData = check.body().path("data");
        assertThat(checkData.path("permissionCode").asText()).isEqualTo("sys:user:list");
        assertThat(checkData.path("allowed").asBoolean()).isTrue();
    }

    @Tag("AC-ROLE-02-03")
    @Test
    void deleteUserForbiddenWithoutPermissionTargetUnchanged() {
        long listMenu = seedMenuRow(0L, "用户查询接口权限", 2, "sys:user:list", 1, 1);
        long actorRole = seedRole("仅查询用户角色", "AUTHZ_ENF_DEL_ACTOR", 1, 4, 0);
        assignRoleMenu(actorRole, listMenu);
        TestUser actor = seedNormalUser("authz_enf_del_lisi", 1L);
        assignUserRole(actor.userId(), actorRole);

        long adminRole = seedRole("全部范围查询管理员", "AUTHZ_ENF_DEL_ADMIN", 1, 1, 0);
        assignRoleMenu(adminRole, listMenu);
        TestUser admin = seedNormalUser("authz_enf_del_admin", 1L);
        assignUserRole(admin.userId(), adminRole);

        TestUser target = seedNormalUser("authz_enf_del_target", 1L);
        double deniedBefore = deniedCount();

        HttpResult denied = requestJson(
                "DELETE",
                "/v1/users/" + target.userId() + "?version=0",
                null,
                token(actor),
                idempotencyHeaders("AUTHZ-ENF-DELETE-FORBID-1"));

        assertApiError(denied, 403, 100003, "无操作权限");
        assertThat(deniedCount()).isEqualTo(deniedBefore + 1.0d);
        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT login_account, real_name, dept_id, enable_status, version, is_deleted "
                        + "FROM user_account WHERE id = ?",
                target.userId());
        assertThat(String.valueOf(row.get("login_account"))).isEqualTo("authz_enf_del_target");
        assertThat(String.valueOf(row.get("real_name"))).isEqualTo("name_authz_enf_del_target");
        assertThat(((Number) row.get("dept_id")).longValue()).isEqualTo(1L);
        assertThat(((Number) row.get("enable_status")).intValue()).isEqualTo(1);
        assertThat(((Number) row.get("version")).intValue()).isZero();
        assertThat(((Number) row.get("is_deleted")).intValue()).isZero();

        HttpResult detail = requestJson(
                "GET", "/v1/users/" + target.userId(), null, token(admin), null);
        assertOk(detail);
        JsonNode detailData = detail.body().path("data");
        assertThat(detailData.path("userId").asText()).isEqualTo(String.valueOf(target.userId()));
        assertThat(detailData.path("loginAccount").asText()).isEqualTo("a***t");
        assertThat(detailData.path("deptId").asText()).isEqualTo("1");
        assertThat(detailData.path("version").asInt()).isZero();
        assertThat(detailData.path("enableStatus").asText()).isEqualTo("ENABLED");
    }

    @Tag("AC-ROLE-02-04")
    @Test
    void builtinAdminCanDeleteNormalUserWithoutExplicitPermission() {
        TestUser admin = seedNormalUser("authz_enf_super_admin", 1L);
        long builtinRole = seedRole("内置超级管理员角色", "AUTHZ_ENF_SUPER_ROLE", 1, 4, 1);
        assignUserRole(admin.userId(), builtinRole);
        TestUser target = seedNormalUser("authz_enf_super_target", 1L);
        String adminToken = token(admin);

        HttpResult deleted = requestJson(
                "DELETE",
                "/v1/users/" + target.userId() + "?version=0",
                null,
                adminToken,
                idempotencyHeaders("AUTHZ-ENF-SUPER-DELETE-1"));

        assertOk(deleted);
        assertThat(deleted.body().path("data").isNull()).isTrue();
        HttpResult detail = requestJson(
                "GET", "/v1/users/" + target.userId(), null, adminToken, null);
        assertApiError(detail, 404, 100004, "资源不存在");
        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT login_account, real_name, dept_id, enable_status, version, is_deleted, delete_token "
                        + "FROM user_account WHERE id = ?",
                target.userId());
        assertThat(((Number) row.get("is_deleted")).intValue()).isEqualTo(1);
        assertThat(((Number) row.get("delete_token")).longValue()).isEqualTo(target.userId());
        assertThat(String.valueOf(row.get("login_account"))).isEmpty();
        assertThat(String.valueOf(row.get("real_name"))).isEmpty();
        assertThat(((Number) row.get("dept_id")).longValue()).isZero();
        assertThat(((Number) row.get("version")).intValue()).isEqualTo(1);
    }

    @Tag("AC-ROLE-02-05")
    @Test
    void roleDisabledRevokesPermissionWithoutRelogin() {
        long menuId = seedMenuRow(0L, "用户管理菜单", 2, "sys:user:list", 1, 1);
        long roleId = seedRole("将停用角色", "AUTHZ_ENF_DISABLE_ROLE", 1, 4, 0);
        assignRoleMenu(roleId, menuId);
        TestUser user = seedNormalUser("authz_enf_disable_user", 1L);
        assignUserRole(user.userId(), roleId);
        String userToken = token(user);
        assertOk(requestJson("GET", "/v1/users", null, userToken, null));

        String admin = loginWithPermissions("authz_enf_disable_admin", PERMISSION_STATUS);
        HttpResult status = updateStatus(
                admin, String.valueOf(roleId), body("enableStatus", "DISABLED", "version", 0),
                "AUTHZ-ENF-ROLE-DISABLE-1");
        assertOk(status);
        assertThat(status.body().path("data").path("enableStatus").asText()).isEqualTo("DISABLED");
        assertThat(status.body().path("data").path("version").asInt()).isEqualTo(1);

        double deniedBefore = deniedCount();
        HttpResult denied = requestJson("GET", "/v1/users", null, userToken, null);
        assertApiError(denied, 403, 100003, "无操作权限");
        assertThat(deniedCount()).isEqualTo(deniedBefore + 1.0d);
    }

    @Tag("AC-ROLE-02-05")
    @Test
    void permissionRevokedFromRoleDeniesAccessWithoutRelogin() {
        long menuId = seedMenuRow(0L, "用户管理菜单", 2, "sys:user:list", 1, 1);
        long roleId = seedRole("将取消权限角色", "AUTHZ_ENF_REVOKE_ROLE", 1, 4, 0);
        assignRoleMenu(roleId, menuId);
        TestUser user = seedNormalUser("authz_enf_revoke_user", 1L);
        assignUserRole(user.userId(), roleId);
        String userToken = token(user);
        assertOk(requestJson("GET", "/v1/users", null, userToken, null));

        String admin = loginWithPermissions("authz_enf_revoke_admin", PERMISSION_ASSIGN);
        HttpResult assigned = assignMenus(
                admin, String.valueOf(roleId), body("menuIds", List.of(), "version", 0),
                "AUTHZ-ENF-ROLE-REVOKE-1");
        assertOk(assigned);
        assertThat(assigned.body().path("data").path("version").asInt()).isEqualTo(1);

        double deniedBefore = deniedCount();
        HttpResult denied = requestJson("GET", "/v1/users", null, userToken, null);
        assertApiError(denied, 403, 100003, "无操作权限");
        assertThat(deniedCount()).isEqualTo(deniedBefore + 1.0d);
    }

    @Tag("AC-ROLE-02-20")
    @Test
    void superAdminDataScopeIsAllAndCheckAllows() {
        TestUser admin = seedNormalUser("authz_enf_super_scope", 1L);
        long builtinRole = seedRole("内置超级管理员范围角色", "AUTHZ_ENF_SCOPE_ROLE", 1, 4, 1);
        assignUserRole(admin.userId(), builtinRole);
        String token = token(admin);

        HttpResult scope = requestJson("GET", "/v1/authz/data-scope", null, token, null);
        assertOk(scope);
        JsonNode scopeData = scope.body().path("data");
        assertThat(scopeData.path("all").asBoolean()).isTrue();
        assertThat(scopeData.path("includeSelf").asBoolean()).isTrue();
        assertThat(scopeData.path("deptIds").isArray()).isTrue();
        assertThat(scopeData.path("deptIds")).isEmpty();

        HttpResult check = requestJson(
                "GET", "/v1/authz/data-scope/check?ownerDeptId=900001&ownerUserId=900002", null, token, null);
        assertOk(check);
        assertThat(check.body().path("data").path("allowed").asBoolean()).isTrue();
    }

    private TestUser seedNormalUser(String loginAccount, long deptId) {
        String password = newTestPassword();
        var keyHolder = new org.springframework.jdbc.support.GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO user_account (login_account, real_name, dept_id, enable_status, is_initial_admin) "
                            + "VALUES (?, ?, ?, 1, 0)",
                    Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, loginAccount);
            statement.setString(2, "name_" + loginAccount);
            statement.setLong(3, deptId);
            return statement;
        }, keyHolder);
        long userId = keyHolder.getKey().longValue();
        jdbcTemplate.update(
                "INSERT INTO auth_credential (user_id, password_hash, password_changed_time, failed_attempt_count, "
                        + "is_password_change_required) VALUES (?, ?, ?, 0, 0)",
                userId, passwordEncoder.encode(password), nowLocal());
        return new TestUser(userId, loginAccount, password);
    }

    private String token(TestUser user) {
        return loginAndGetToken(user.loginAccount(), user.password());
    }

    private double deniedCount() {
        Counter counter = meterRegistry.find(PermissionDeniedMetrics.METRIC_NAME).counter();
        return counter == null ? 0.0d : counter.count();
    }

    private void assertOk(HttpResult result) {
        assertThat(result.status()).as("HTTP 状态 body=%s", result.rawBody()).isEqualTo(200);
        assertThat(result.body().path("code").asInt()).as("业务码 body=%s", result.rawBody()).isZero();
        assertThat(result.body().path("message").asText()).isEqualTo("success");
    }

    private record TestUser(long userId, String loginAccount, String password) {
    }
}
