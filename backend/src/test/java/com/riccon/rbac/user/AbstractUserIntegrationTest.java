package com.riccon.rbac.user;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.support.GeneratedKeyHolder;

import com.riccon.rbac.platform.AbstractIntegrationTest;

import tools.jackson.databind.JsonNode;

/**
 * 用户管理集成测试公共夹具：用户/角色/部门种子、登录、HTTP 请求与审计查询。
 */
public abstract class AbstractUserIntegrationTest extends AbstractIntegrationTest {

    protected static final String PWD_VALID_8 = "Abcd1234";
    protected static final String PWD_VALID_10 = "Abcd123456";
    protected static final String PWD_OLD_VALID = "Oldp1234";
    protected static final String PWD_NEW_VALID = "Newp5678";
    protected static final String PERM_LIST = "sys:user:list";
    protected static final String PERM_CREATE = "sys:user:create";
    protected static final String PERM_UPDATE = "sys:user:update";
    protected static final String PERM_STATUS = "sys:user:status";
    protected static final String PERM_RESET = "sys:user:reset-password";
    protected static final String PERM_DELETE = "sys:user:delete";
    protected static final String PERM_SENSITIVE = "sys:sensitive-data:view";

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    protected long seedRole(String roleCode, int enableStatus, int dataScopeType) {
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO role_info (role_name, role_code, enable_status, data_scope_type, remark, is_builtin) "
                            + "VALUES (?, ?, ?, ?, '', 0)",
                    Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, roleCode + "_NAME");
            statement.setString(2, roleCode);
            statement.setInt(3, enableStatus);
            statement.setInt(4, dataScopeType);
            return statement;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    protected long seedRoleWithPermissions(String roleCode, int dataScopeType, String... permissions) {
        long roleId = seedRole(roleCode, 1, dataScopeType);
        grantRolePermissions(roleId, roleCode, permissions);
        return roleId;
    }

    protected void grantRolePermissions(long roleId, String codePrefix, String... permissions) {
        for (int i = 0; i < permissions.length; i++) {
            String permission = permissions[i];
            List<Long> existing = jdbcTemplate.queryForList(
                    "SELECT id FROM menu_node WHERE permission_code = ? AND is_deleted = 0 LIMIT 1",
                    Long.class, permission);
            long menuId;
            if (existing.isEmpty()) {
                GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
                final String p = permission;
                final String name = codePrefix + "_" + permission + "_" + i;
                jdbcTemplate.update(connection -> {
                    PreparedStatement statement = connection.prepareStatement(
                            "INSERT INTO menu_node (parent_id, menu_name, menu_type, permission_code, display_order, "
                                    + "enable_status) VALUES (0, ?, 2, ?, 1, 1)",
                            Statement.RETURN_GENERATED_KEYS);
                    statement.setString(1, name);
                    statement.setString(2, p);
                    return statement;
                }, keyHolder);
                menuId = keyHolder.getKey().longValue();
            } else {
                menuId = existing.get(0);
            }
            jdbcTemplate.update("INSERT INTO role_menu (role_id, menu_id) VALUES (?, ?)", roleId, menuId);
        }
    }

    protected long seedUserWithDept(
            String loginAccount, String realName, int enableStatus, String rawPassword, long deptId,
            boolean initialAdmin) {
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO user_account (login_account, real_name, dept_id, enable_status, is_initial_admin) "
                            + "VALUES (?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, loginAccount);
            statement.setString(2, realName);
            statement.setLong(3, deptId);
            statement.setInt(4, enableStatus);
            statement.setInt(5, initialAdmin ? 1 : 0);
            return statement;
        }, keyHolder);
        long userId = keyHolder.getKey().longValue();
        String hash = passwordEncoder.encode(rawPassword);
        jdbcTemplate.update(
                "INSERT INTO auth_credential (user_id, password_hash, password_changed_time, failed_attempt_count, "
                        + "is_password_change_required) VALUES (?, ?, ?, 0, 0)",
                userId, hash, nowLocal());
        return userId;
    }

    protected long seedUserSimple(String loginAccount, String realName, int enableStatus, String rawPassword) {
        return seedUserWithDept(loginAccount, realName, enableStatus, rawPassword, 1L, false);
    }

    protected void bindUserRole(long userId, long roleId) {
        jdbcTemplate.update("INSERT INTO user_role (user_id, role_id) VALUES (?, ?)", userId, roleId);
    }

    protected long seedAdmin(
            String loginAccount, String password, long deptId, int dataScopeType, boolean sensitive, String... perms) {
        long userId = seedUserWithDept(loginAccount, loginAccount + "_NAME", 1, password, deptId, false);
        String code = "ROLE_" + loginAccount.toUpperCase();
        long roleId = seedRole(code, 1, dataScopeType);
        String[] all = sensitive
                ? java.util.Arrays.copyOf(perms, perms.length + 1)
                : perms;
        if (sensitive) {
            all[perms.length] = PERM_SENSITIVE;
        }
        grantRolePermissions(roleId, code, all);
        bindUserRole(userId, roleId);
        return userId;
    }

    protected String loginToken(String loginAccount, String password) {
        String captchaId = issueCaptchaData().path("captchaId").asText();
        HttpResult result = login(loginAccount, password, captchaId, FIXED_CAPTCHA_CODE);
        assertThat(result.status()).as("login status body=%s", result.rawBody()).isEqualTo(200);
        assertThat(result.body().path("code").asInt()).isZero();
        return result.body().path("data").path("token").asText();
    }

    protected String loginAsAdmin(
            String loginAccount, long deptId, int dataScopeType, boolean sensitive, String... perms) {
        String password = PWD_VALID_8;
        seedAdmin(loginAccount, password, deptId, dataScopeType, sensitive, perms);
        return loginToken(loginAccount, password);
    }

    protected long insertDept(long parentId, String deptName, int displayOrder) {
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO dept_node (parent_id, dept_name, display_order, remark, is_root) "
                            + "VALUES (?, ?, ?, '', 0)",
                    Statement.RETURN_GENERATED_KEYS);
            statement.setLong(1, parentId);
            statement.setString(2, deptName);
            statement.setInt(3, displayOrder);
            return statement;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    protected Map<String, Object> createUserBody(
            String loginAccount, String realName, String deptId, List<String> roleIds, String initialPassword) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("loginAccount", loginAccount);
        body.put("realName", realName);
        if (deptId != null) {
            body.put("deptId", deptId);
        }
        if (roleIds != null) {
            body.put("roleIds", roleIds);
        }
        body.put("initialPassword", initialPassword);
        return body;
    }

    protected Map<String, String> idempotency(String key) {
        Map<String, String> headers = new LinkedHashMap<>();
        if (key != null) {
            headers.put("Idempotency-Key", key);
        }
        return headers;
    }

    protected HttpResult request(
            String method, String path, Object body, String token, Map<String, String> extraHeaders) {
        try {
            String json = body == null ? "" : objectMapper.writeValueAsString(body);
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl() + path))
                    .timeout(Duration.ofSeconds(20));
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
                extraHeaders.forEach((key, value) -> {
                    if (value != null) {
                        builder.header(key, value);
                    }
                });
            }
            HttpResponse<String> response = HTTP_CLIENT.send(
                    builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            String raw = response.body() == null ? "" : response.body();
            return new HttpResult(
                    response.statusCode(),
                    raw.isBlank() ? objectMapper.nullNode() : objectMapper.readTree(raw),
                    response.headers().map(),
                    raw);
        } catch (IOException exception) {
            throw new IllegalStateException("HTTP " + method + " 请求失败: " + path, exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("HTTP " + method + " 请求被中断: " + path, exception);
        }
    }

    protected HttpResult getUsers(String token, String query) {
        return request("GET", "/v1/users" + (query == null || query.isBlank() ? "" : "?" + query), null, token, null);
    }

    protected HttpResult createUser(String token, Map<String, Object> body, String key) {
        return request("POST", "/v1/users", body, token, idempotency(key));
    }

    protected HttpResult updateUser(String token, long userId, Map<String, Object> body, String key) {
        return request("PUT", "/v1/users/" + userId, body, token, idempotency(key));
    }

    protected HttpResult updateStatus(String token, long userId, String status, int version, String key) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("enableStatus", status);
        body.put("version", version);
        return request("PUT", "/v1/users/" + userId + "/status", body, token, idempotency(key));
    }

    protected HttpResult resetPassword(String token, long userId, String newPassword, int version, String key) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("newPassword", newPassword);
        body.put("version", version);
        return request("POST", "/v1/users/" + userId + "/password-reset", body, token, idempotency(key));
    }

    protected HttpResult deleteUser(String token, long userId, Integer version, String key) {
        String path = "/v1/users/" + userId + (version == null ? "" : "?version=" + version);
        return request("DELETE", path, null, token, idempotency(key));
    }

    protected HttpResult fullInfo(String token, long userId) {
        return request("POST", "/v1/users/" + userId + "/full-info", null, token, null);
    }

    protected int countOperationLogs(int operationType, long targetId, int resultStatus) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_operation_log WHERE module_type = 2 AND operation_type = ? "
                        + "AND target_id = ? AND result_status = ?",
                Integer.class, operationType, String.valueOf(targetId), resultStatus);
        return count == null ? 0 : count;
    }

    protected Map<String, Object> singleOperationLog(long targetId, int operationType, int resultStatus) {
        return jdbcTemplate.queryForMap(
                "SELECT * FROM audit_operation_log WHERE module_type = 2 AND operation_type = ? "
                        + "AND target_id = ? AND result_status = ? ORDER BY id DESC LIMIT 1",
                operationType, String.valueOf(targetId), resultStatus);
    }

    protected int activeUserCount() {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_account WHERE is_deleted = 0", Integer.class);
        return count == null ? 0 : count;
    }

    protected void assertError(HttpResult result, int status, int code, String message) {
        assertThat(result.status()).as("HTTP body=%s", result.rawBody()).isEqualTo(status);
        assertThat(result.body().path("code").asInt()).as("code body=%s", result.rawBody()).isEqualTo(code);
        assertThat(result.body().path("message").asText()).isEqualTo(message);
        assertThat(result.body().path("data").isNull()).isTrue();
    }

    protected void assertReplay(HttpResult first, HttpResult second) {
        assertThat(second.status()).isEqualTo(first.status());
        assertThat(second.body().path("code").asInt()).isEqualTo(first.body().path("code").asInt());
        assertThat(second.body().path("data").toString()).isEqualTo(first.body().path("data").toString());
        assertThat(header(second, "Idempotent-Replay")).isEqualTo("true");
    }

    protected void assertConflict(HttpResult result) {
        assertError(result, 409, 100006, "幂等键对应的请求参数不一致");
        assertThat(header(result, "Idempotent-Replay")).isNull();
    }

    protected Map<String, Object> updateBody(
            String realName, String deptId, List<String> roleIds, String enableStatus, int version) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("realName", realName);
        body.put("deptId", deptId);
        body.put("roleIds", roleIds);
        body.put("enableStatus", enableStatus);
        body.put("version", version);
        return body;
    }

    protected int count(String sql, Object... args) {
        Integer value = jdbcTemplate.queryForObject(sql, Integer.class, args);
        return value == null ? 0 : value;
    }

    protected List<Long> userIds(JsonNode list) {
        List<Long> ids = new ArrayList<>();
        for (var node : list) {
            ids.add(node.path("userId").asLong());
        }
        return ids;
    }

    protected JsonNode findByLoginMask(JsonNode list, String masked) {
        for (var node : list) {
            if (masked.equals(node.path("loginAccount").asText())) {
                return node;
            }
        }
        return null;
    }

    protected JsonNode findByUserId(JsonNode list, long userId) {
        for (var node : list) {
            if (node.path("userId").asLong() == userId) {
                return node;
            }
        }
        return null;
    }
}
