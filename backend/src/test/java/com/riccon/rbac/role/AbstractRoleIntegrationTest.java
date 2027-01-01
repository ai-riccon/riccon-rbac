package com.riccon.rbac.role;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Types;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.support.GeneratedKeyHolder;

import com.riccon.rbac.platform.AbstractIntegrationTest;

import tools.jackson.databind.JsonNode;

/**
 * 角色模块集成测试公共夹具：登录授权、角色/菜单/部门/用户角色数据构造、HTTP 调用与审计查询。
 */
public abstract class AbstractRoleIntegrationTest extends AbstractIntegrationTest {

    protected static final String PERMISSION_LIST = "sys:role:list";
    protected static final String PERMISSION_CREATE = "sys:role:create";
    protected static final String PERMISSION_UPDATE = "sys:role:update";
    protected static final String PERMISSION_ASSIGN = "sys:role:assign-permissions";
    protected static final String PERMISSION_DATA_SCOPE = "sys:role:data-scope";
    protected static final String PERMISSION_STATUS = "sys:role:status";
    protected static final String PERMISSION_DELETE = "sys:role:delete";
    protected static final int MODULE_ROLE = 3;
    protected static final int TARGET_ROLE = 2;
    protected static final int OP_CREATE = 1;
    protected static final int OP_UPDATE = 2;
    protected static final int OP_DELETE = 3;
    protected static final int OP_ENABLE = 4;
    protected static final int OP_DISABLE = 5;
    protected static final int OP_ASSIGN = 6;
    protected static final int OP_DATA_SCOPE = 7;
    protected static final int RESULT_SUCCESS = 1;
    protected static final int RESULT_FAILURE = 2;

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    protected String loginAsBuiltin(String loginAccount) {
        String password = newTestPassword();
        long userId = seedEnabledUser(loginAccount, loginAccount + "_NAME", password);
        long roleId = seedRole("ROLE_" + loginAccount.toUpperCase(), 1);
        assignUserRole(userId, roleId);
        return loginAndGetToken(loginAccount, password);
    }

    protected String loginWithPermissions(String loginAccount, String... permissionCodes) {
        String password = newTestPassword();
        long userId = seedEnabledUser(loginAccount, loginAccount + "_NAME", password);
        if (permissionCodes.length > 0) {
            long roleId = seedRole("ROLE_" + loginAccount.toUpperCase(), 0);
            for (int index = 0; index < permissionCodes.length; index++) {
                String permissionCode = permissionCodes[index];
                long menuId = findOrInsertPermissionMenu(loginAccount, permissionCode, index);
                jdbcTemplate.update("INSERT INTO role_menu (role_id, menu_id) VALUES (?, ?)", roleId, menuId);
            }
            assignUserRole(userId, roleId);
        }
        return loginAndGetToken(loginAccount, password);
    }

    protected String loginWithoutPermissions(String loginAccount) {
        String password = newTestPassword();
        seedEnabledUser(loginAccount, loginAccount + "_NAME", password);
        return loginAndGetToken(loginAccount, password);
    }

    protected String loginWithRole(String loginAccount, long roleId) {
        String password = newTestPassword();
        long userId = seedEnabledUser(loginAccount, loginAccount + "_NAME", password);
        assignUserRole(userId, roleId);
        return loginAndGetToken(loginAccount, password);
    }

    protected long createUserWithPassword(String loginAccount, String password) {
        return seedEnabledUser(loginAccount, loginAccount + "_NAME", password);
    }

    protected String loginAndGetToken(String loginAccount, String password) {
        String captchaId = issueCaptchaData().path("captchaId").asText();
        HttpResult result = login(loginAccount, password, captchaId, FIXED_CAPTCHA_CODE);
        assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().path("code").asInt()).isZero();
        return result.body().path("data").path("token").asText();
    }

    protected long seedRole(String roleCode, int builtin) {
        return seedRole(roleCode + "_NAME", roleCode, 1, 4, builtin);
    }

    protected long seedRole(
            String roleName, String roleCode, int enableStatus, int dataScopeType, int builtin) {
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO role_info (role_name, role_code, enable_status, data_scope_type, remark, "
                            + "is_builtin, version, is_deleted, delete_token, create_time, update_time) "
                            + "VALUES (?, ?, ?, ?, '', ?, 0, 0, 0, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, roleName);
            statement.setString(2, roleCode);
            statement.setInt(3, enableStatus);
            statement.setInt(4, dataScopeType);
            statement.setInt(5, builtin);
            statement.setObject(6, nowLocal());
            statement.setObject(7, nowLocal());
            return statement;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    protected long seedMenuRow(
            long parentId, String menuName, int menuType, String permissionCode, int enableStatus) {
        return seedMenuRow(parentId, menuName, menuType, permissionCode, enableStatus, 1);
    }

    protected long seedMenuRow(
            long parentId, String menuName, int menuType, String permissionCode, int enableStatus,
            int displayOrder) {
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO menu_node (parent_id, menu_name, menu_type, permission_code, display_order, "
                            + "enable_status, version, is_deleted, delete_token, create_time, update_time) "
                            + "VALUES (?, ?, ?, ?, ?, ?, 0, 0, 0, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            statement.setLong(1, parentId);
            statement.setString(2, menuName);
            statement.setInt(3, menuType);
            if (permissionCode == null) {
                statement.setNull(4, Types.VARCHAR);
            } else {
                statement.setString(4, permissionCode);
            }
            statement.setInt(5, displayOrder);
            statement.setInt(6, enableStatus);
            statement.setObject(7, nowLocal());
            statement.setObject(8, nowLocal());
            return statement;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    protected long seedDeptRow(long parentId, String deptName) {
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO dept_node (parent_id, dept_name, display_order, is_root, version, is_deleted, "
                            + "delete_token, create_time, update_time) "
                            + "VALUES (?, ?, 1, 0, 0, 0, 0, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            statement.setLong(1, parentId);
            statement.setString(2, deptName);
            statement.setObject(3, nowLocal());
            statement.setObject(4, nowLocal());
            return statement;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    protected void assignUserRole(long userId, long roleId) {
        jdbcTemplate.update("INSERT INTO user_role (user_id, role_id) VALUES (?, ?)", userId, roleId);
    }

    protected void assignRoleMenu(long roleId, long menuId) {
        jdbcTemplate.update("INSERT INTO role_menu (role_id, menu_id) VALUES (?, ?)", roleId, menuId);
    }

    private long findOrInsertPermissionMenu(String loginAccount, String permissionCode, int index) {
        List<Long> existing = jdbcTemplate.queryForList(
                "SELECT id FROM menu_node WHERE permission_code = ? AND is_deleted = 0 LIMIT 1",
                Long.class,
                permissionCode);
        if (!existing.isEmpty()) {
            jdbcTemplate.update("UPDATE menu_node SET enable_status = 1 WHERE id = ?", existing.get(0));
            return existing.get(0);
        }
        return seedMenuRow(
                0L,
                loginAccount + "_" + index,
                2,
                permissionCode,
                1,
                index + 1);
    }

    protected HttpResult getRoles(String token, String query) {
        String path = query == null || query.isBlank() ? "/v1/roles" : "/v1/roles?" + query;
        return requestJson("GET", path, null, token, null);
    }

    protected HttpResult getRoleDetail(String token, String roleId) {
        return requestJson("GET", "/v1/roles/" + roleId, null, token, null);
    }

    protected HttpResult createRole(String token, Object body, String idempotencyKey) {
        return requestJson("POST", "/v1/roles", body, token, idempotencyHeaders(idempotencyKey));
    }

    protected HttpResult updateRole(String token, String roleId, Object body, String idempotencyKey) {
        return requestJson("PUT", "/v1/roles/" + roleId, body, token, idempotencyHeaders(idempotencyKey));
    }

    protected HttpResult assignMenus(String token, String roleId, Object body, String idempotencyKey) {
        return requestJson(
                "PUT", "/v1/roles/" + roleId + "/menus", body, token, idempotencyHeaders(idempotencyKey));
    }

    protected HttpResult updateDataScope(String token, String roleId, Object body, String idempotencyKey) {
        return requestJson(
                "PUT", "/v1/roles/" + roleId + "/data-scope", body, token, idempotencyHeaders(idempotencyKey));
    }

    protected HttpResult updateStatus(String token, String roleId, Object body, String idempotencyKey) {
        return requestJson(
                "PUT", "/v1/roles/" + roleId + "/status", body, token, idempotencyHeaders(idempotencyKey));
    }

    protected HttpResult deleteRole(String token, String roleId, Object version, String idempotencyKey) {
        String path = version == null ? "/v1/roles/" + roleId : "/v1/roles/" + roleId + "?version=" + version;
        return requestJson("DELETE", path, null, token, idempotencyHeaders(idempotencyKey));
    }

    protected Map<String, String> idempotencyHeaders(String idempotencyKey) {
        Map<String, String> headers = new LinkedHashMap<>();
        if (idempotencyKey != null) {
            headers.put("Idempotency-Key", idempotencyKey);
        }
        return headers;
    }

    protected Map<String, Object> body(Object... pairs) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int index = 0; index < pairs.length; index += 2) {
            map.put(String.valueOf(pairs[index]), pairs[index + 1]);
        }
        return map;
    }

    protected Map<String, Object> createBody(String roleName, String roleCode) {
        return body("roleName", roleName, "roleCode", roleCode);
    }

    protected HttpResult requestJson(
            String method, String path, Object body, String token, Map<String, String> extraHeaders) {
        try {
            String json = body == null ? "" : objectMapper.writeValueAsString(body);
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl() + path))
                    .timeout(Duration.ofSeconds(15));
            if ("GET".equals(method)) {
                builder.GET();
            } else if ("DELETE".equals(method)) {
                builder.header("Content-Type", "application/json");
                builder.method("DELETE", HttpRequest.BodyPublishers.noBody());
            } else {
                builder.header("Content-Type", "application/json");
                builder.method(method, body == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8));
            }
            if (token != null) {
                builder.header("Authorization", "Bearer " + token);
            }
            if (extraHeaders != null) {
                for (Map.Entry<String, String> entry : extraHeaders.entrySet()) {
                    if (entry.getValue() != null) {
                        builder.header(entry.getKey(), entry.getValue());
                    }
                }
            }
            HttpResponse<String> response = HTTP_CLIENT.send(
                    builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            String rawBody = response.body() == null ? "" : response.body();
            return new HttpResult(
                    response.statusCode(),
                    rawBody.isBlank() ? objectMapper.nullNode() : objectMapper.readTree(rawBody),
                    response.headers().map(),
                    rawBody);
        } catch (IOException exception) {
            throw new IllegalStateException("HTTP " + method + " 请求失败: " + path, exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("HTTP " + method + " 请求被中断: " + path, exception);
        }
    }

    protected List<Map<String, Object>> operationLogs(long targetId, int operationType) {
        return jdbcTemplate.queryForList(
                "SELECT module_type, operation_type, target_type, target_id, target_name, result_status, "
                        + "change_before, change_after, failure_reason, operator_account, source_ip, operate_time "
                        + "FROM audit_operation_log WHERE module_type = ? AND target_type = ? "
                        + "AND operation_type = ? AND target_id = ? ORDER BY id",
                MODULE_ROLE,
                TARGET_ROLE,
                operationType,
                String.valueOf(targetId));
    }

    protected int successAuditCount(long targetId, int operationType) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_operation_log WHERE module_type = ? AND target_type = ? "
                        + "AND operation_type = ? AND target_id = ? AND result_status = ?",
                Integer.class,
                MODULE_ROLE,
                TARGET_ROLE,
                operationType,
                String.valueOf(targetId),
                RESULT_SUCCESS);
        return count == null ? 0 : count;
    }

    protected List<Long> roleMenuIds(long roleId) {
        return jdbcTemplate.queryForList(
                "SELECT menu_id FROM role_menu WHERE role_id = ? AND is_deleted = 0 ORDER BY menu_id",
                Long.class,
                roleId);
    }

    protected List<Long> roleDeptIds(long roleId) {
        return jdbcTemplate.queryForList(
                "SELECT dept_id FROM role_data_scope_dept WHERE role_id = ? AND is_deleted = 0 ORDER BY dept_id",
                Long.class,
                roleId);
    }

    protected int activeRoleCount() {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM role_info WHERE is_deleted = 0", Integer.class);
        return count == null ? 0 : count;
    }

    protected void assertApiError(HttpResult result, int status, int code, String message) {
        assertThat(result.status()).as("HTTP 状态 body=%s", result.rawBody()).isEqualTo(status);
        assertThat(result.body().path("code").asInt()).as("业务码 body=%s", result.rawBody()).isEqualTo(code);
        if (message != null) {
            assertThat(result.body().path("message").asText()).as("消息 body=%s", result.rawBody())
                    .isEqualTo(message);
        }
        assertThat(result.body().path("data").isNull()).as("data 应为 null body=%s", result.rawBody()).isTrue();
    }

    protected void assertSameResult(HttpResult replay, HttpResult first) {
        assertThat(replay.status()).isEqualTo(first.status());
        assertThat(replay.body().path("code").asInt()).isEqualTo(first.body().path("code").asInt());
        assertThat(replay.body().path("message").asText()).isEqualTo(first.body().path("message").asText());
        assertThat(replay.body().path("data")).isEqualTo(first.body().path("data"));
    }

    protected LocalDateTime auditTime(int offsetSeconds) {
        return nowLocal().plusSeconds(offsetSeconds);
    }

    protected void assertMatrixCreate(String admin1, String admin2) {
        String key = "IDEM-ROLE-030-CREATE";
        Map<String, Object> request = createBody("矩阵角色", "TEST_MATRIX_CREATE");
        HttpResult first = createRole(admin1, request, key);
        assertThat(first.status()).isEqualTo(200);
        HttpResult replay = createRole(admin1, request, key);
        assertSameResult(replay, first);
        assertThat(header(replay, "Idempotent-Replay")).isEqualTo("true");
        assertApiError(createRole(admin1, createBody("矩阵角色改", "TEST_MATRIX_CREATE"), key),
                409, 100006, "幂等键对应的请求参数不一致");
        assertApiError(createRole(admin2, createBody("另一角色", "TEST_MATRIX_CREATE_B"), key),
                409, 100006, "幂等键对应的请求参数不一致");
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM role_info WHERE role_code = ? AND is_deleted = 0",
                Integer.class, "TEST_MATRIX_CREATE");
        assertThat(count).isEqualTo(1);
        long roleId = Long.parseLong(first.body().path("data").path("roleId").asText());
        assertThat(successAuditCount(roleId, OP_CREATE)).isEqualTo(1);
    }

    protected void assertMatrixUpdate(String admin1, String admin2) {
        String key = "IDEM-ROLE-030-UPDATE";
        long roleId = seedRole("矩阵更新", "TEST_MATRIX_UPDATE", 1, 4, 0);
        Map<String, Object> request = body(
                "roleName", "矩阵更新改", "roleCode", "TEST_MATRIX_UPDATE", "remark", "矩阵说明", "version", 0);
        HttpResult first = updateRole(admin1, String.valueOf(roleId), request, key);
        assertThat(first.status()).isEqualTo(200);
        HttpResult replay = updateRole(admin1, String.valueOf(roleId), request, key);
        assertSameResult(replay, first);
        assertThat(header(replay, "Idempotent-Replay")).isEqualTo("true");
        assertApiError(updateRole(admin1, String.valueOf(roleId), body(
                "roleName", "矩阵更新再改", "roleCode", "TEST_MATRIX_UPDATE", "remark", "矩阵说明", "version", 0),
                key), 409, 100006, "幂等键对应的请求参数不一致");
        assertApiError(updateRole(admin2, String.valueOf(roleId), request, key),
                409, 100006, "幂等键对应的请求参数不一致");
        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT role_name, version FROM role_info WHERE id = ?", roleId);
        assertThat(String.valueOf(row.get("role_name"))).isEqualTo("矩阵更新改");
        assertThat(((Number) row.get("version")).intValue()).isEqualTo(1);
        assertThat(successAuditCount(roleId, OP_UPDATE)).isEqualTo(1);
    }

    protected void assertMatrixAssign(String admin1, String admin2, long menuId) {
        String key = "IDEM-ROLE-030-ASSIGN";
        long roleId = seedRole("矩阵授权", "TEST_MATRIX_ASSIGN", 1, 4, 0);
        Map<String, Object> request = body("menuIds", List.of(String.valueOf(menuId)), "version", 0);
        HttpResult first = assignMenus(admin1, String.valueOf(roleId), request, key);
        assertThat(first.status()).isEqualTo(200);
        HttpResult replay = assignMenus(admin1, String.valueOf(roleId), request, key);
        assertSameResult(replay, first);
        assertThat(header(replay, "Idempotent-Replay")).isEqualTo("true");
        assertApiError(assignMenus(admin1, String.valueOf(roleId),
                body("menuIds", List.of(), "version", 0), key), 409, 100006, "幂等键对应的请求参数不一致");
        assertApiError(assignMenus(admin2, String.valueOf(roleId), request, key),
                409, 100006, "幂等键对应的请求参数不一致");
        assertThat(roleMenuIds(roleId)).containsExactly(menuId);
        assertThat(successAuditCount(roleId, OP_ASSIGN)).isEqualTo(1);
    }

    protected void assertMatrixDataScope(String admin1, String admin2) {
        String key = "IDEM-ROLE-030-SCOPE";
        long roleId = seedRole("矩阵范围", "TEST_MATRIX_SCOPE", 1, 4, 0);
        Map<String, Object> request = body("dataScopeType", "DEPT", "customDeptIds", List.of(), "version", 0);
        HttpResult first = updateDataScope(admin1, String.valueOf(roleId), request, key);
        assertThat(first.status()).isEqualTo(200);
        HttpResult replay = updateDataScope(admin1, String.valueOf(roleId), request, key);
        assertSameResult(replay, first);
        assertThat(header(replay, "Idempotent-Replay")).isEqualTo("true");
        assertApiError(updateDataScope(admin1, String.valueOf(roleId),
                body("dataScopeType", "SELF", "customDeptIds", List.of(), "version", 0), key),
                409, 100006, "幂等键对应的请求参数不一致");
        assertApiError(updateDataScope(admin2, String.valueOf(roleId), request, key),
                409, 100006, "幂等键对应的请求参数不一致");
        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT data_scope_type, version FROM role_info WHERE id = ?", roleId);
        assertThat(((Number) row.get("data_scope_type")).intValue()).isEqualTo(3);
        assertThat(((Number) row.get("version")).intValue()).isEqualTo(1);
        assertThat(successAuditCount(roleId, OP_DATA_SCOPE)).isEqualTo(1);
    }

    protected void assertMatrixStatus(String admin1, String admin2) {
        String key = "IDEM-ROLE-030-STATUS";
        long roleId = seedRole("矩阵启停", "TEST_MATRIX_STATUS", 1, 4, 0);
        Map<String, Object> request = body("enableStatus", "DISABLED", "version", 0);
        HttpResult first = updateStatus(admin1, String.valueOf(roleId), request, key);
        assertThat(first.status()).isEqualTo(200);
        HttpResult replay = updateStatus(admin1, String.valueOf(roleId), request, key);
        assertSameResult(replay, first);
        assertThat(header(replay, "Idempotent-Replay")).isEqualTo("true");
        assertApiError(updateStatus(admin1, String.valueOf(roleId),
                body("enableStatus", "ENABLED", "version", 0), key),
                409, 100006, "幂等键对应的请求参数不一致");
        assertApiError(updateStatus(admin2, String.valueOf(roleId), request, key),
                409, 100006, "幂等键对应的请求参数不一致");
        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT enable_status, version FROM role_info WHERE id = ?", roleId);
        assertThat(((Number) row.get("enable_status")).intValue()).isEqualTo(2);
        assertThat(((Number) row.get("version")).intValue()).isEqualTo(1);
        assertThat(successAuditCount(roleId, OP_DISABLE)).isEqualTo(1);
    }

    protected void assertMatrixDelete(String admin1, String admin2) {
        String key = "IDEM-ROLE-030-DELETE";
        long roleId = seedRole("矩阵删除", "TEST_MATRIX_DELETE", 1, 4, 0);
        HttpResult first = deleteRole(admin1, String.valueOf(roleId), 0, key);
        assertThat(first.status()).isEqualTo(200);
        assertThat(first.body().path("data").isNull()).isTrue();
        HttpResult replay = deleteRole(admin1, String.valueOf(roleId), 0, key);
        assertSameResult(replay, first);
        assertThat(header(replay, "Idempotent-Replay")).isEqualTo("true");
        assertApiError(deleteRole(admin1, String.valueOf(roleId), 1, key),
                409, 100006, "幂等键对应的请求参数不一致");
        assertApiError(deleteRole(admin2, String.valueOf(roleId), 0, key),
                409, 100006, "幂等键对应的请求参数不一致");
        Integer deleted = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM role_info WHERE id = ? AND is_deleted = 1 AND delete_token = id",
                Integer.class, roleId);
        assertThat(deleted).isEqualTo(1);
        assertThat(successAuditCount(roleId, OP_DELETE)).isEqualTo(1);
    }
}
