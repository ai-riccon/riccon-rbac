package com.riccon.rbac.menu;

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
 * 菜单模块集成测试公共夹具：登录获取令牌、授予内置或指定权限、菜单 HTTP 调用与审计查询。
 */
public abstract class AbstractMenuIntegrationTest extends AbstractIntegrationTest {

    protected static final String PERMISSION_LIST = "sys:menu:list";
    protected static final String PERMISSION_CREATE = "sys:menu:create";
    protected static final String PERMISSION_UPDATE = "sys:menu:update";
    protected static final String PERMISSION_STATUS = "sys:menu:status";
    protected static final String PERMISSION_DELETE = "sys:menu:delete";
    protected static final String ROOT_ID = "0";
    protected static final int MODULE_MENU = 4;
    protected static final int TARGET_MENU = 3;
    protected static final int OP_CREATE = 1;
    protected static final int OP_UPDATE = 2;
    protected static final int OP_DELETE = 3;
    protected static final int OP_ENABLE = 4;
    protected static final int OP_DISABLE = 5;
    protected static final int RESULT_SUCCESS = 1;
    protected static final int RESULT_FAILURE = 2;

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    protected String loginAsBuiltin(String loginAccount) {
        String password = newTestPassword();
        long userId = seedEnabledUser(loginAccount, loginAccount + "_NAME", password);
        long roleId = seedRole("ROLE_" + loginAccount.toUpperCase(), 1);
        jdbcTemplate.update("INSERT INTO user_role (user_id, role_id) VALUES (?, ?)", userId, roleId);
        return loginAndGetToken(loginAccount, password);
    }

    protected String loginWithPermissions(String loginAccount, String... permissionCodes) {
        String password = newTestPassword();
        long userId = seedEnabledUser(loginAccount, loginAccount + "_NAME", password);
        if (permissionCodes.length > 0) {
            String roleCode = "ROLE_" + loginAccount.toUpperCase();
            long roleId = seedRole(roleCode, 0);
            for (int index = 0; index < permissionCodes.length; index++) {
                String permissionCode = permissionCodes[index];
                List<Long> existingIds = jdbcTemplate.queryForList(
                        "SELECT id FROM menu_node WHERE permission_code = ? AND is_deleted = 0 LIMIT 1",
                        Long.class,
                        permissionCode);
                long menuId = existingIds.isEmpty()
                        ? insertMenuRow(
                                0L,
                                roleCode + "_" + permissionCode + "_" + index,
                                2,
                                permissionCode,
                                1,
                                1,
                                nowLocal())
                        : existingIds.get(0);
                jdbcTemplate.update("INSERT INTO role_menu (role_id, menu_id) VALUES (?, ?)", roleId, menuId);
            }
            jdbcTemplate.update("INSERT INTO user_role (user_id, role_id) VALUES (?, ?)", userId, roleId);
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
        jdbcTemplate.update("INSERT INTO user_role (user_id, role_id) VALUES (?, ?)", userId, roleId);
        return loginAndGetToken(loginAccount, password);
    }

    protected LocalDateTime currentTime() {
        return nowLocal();
    }

    protected Map<String, Object> queryRow(String sql, Object... args) {
        return jdbcTemplate.queryForMap(sql, args);
    }

    protected List<Map<String, Object>> queryRows(String sql, Object... args) {
        return jdbcTemplate.queryForList(sql, args);
    }

    protected int updateRow(String sql, Object... args) {
        return jdbcTemplate.update(sql, args);
    }

    private String loginAndGetToken(String loginAccount, String password) {
        String captchaId = issueCaptchaData().path("captchaId").asText();
        HttpResult result = login(loginAccount, password, captchaId, FIXED_CAPTCHA_CODE);
        assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().path("code").asInt()).isZero();
        return result.body().path("data").path("token").asText();
    }

    protected long seedRole(String roleCode, int builtin) {
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO role_info (role_name, role_code, enable_status, data_scope_type, is_builtin) "
                            + "VALUES (?, ?, 1, 1, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, roleCode + "_NAME");
            statement.setString(2, roleCode);
            statement.setInt(3, builtin);
            return statement;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    protected HttpResult getMenus(String token) {
        return requestJson("GET", "/v1/menus", null, token, null);
    }

    protected HttpResult createMenu(
            String token,
            String parentId,
            String menuName,
            String menuType,
            String permissionCode,
            Integer displayOrder,
            String enableStatus,
            String idempotencyKey) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("parentId", parentId);
        body.put("menuName", menuName);
        body.put("menuType", menuType);
        body.put("permissionCode", permissionCode);
        body.put("displayOrder", displayOrder);
        if (enableStatus != null) {
            body.put("enableStatus", enableStatus);
        }
        return requestJson("POST", "/v1/menus", body, token, idempotencyHeaders(idempotencyKey));
    }

    protected HttpResult updateMenu(
            String token,
            String menuId,
            String parentId,
            String menuName,
            String menuType,
            String permissionCode,
            Integer displayOrder,
            String enableStatus,
            Integer version,
            String idempotencyKey) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("parentId", parentId);
        body.put("menuName", menuName);
        body.put("menuType", menuType);
        body.put("permissionCode", permissionCode);
        body.put("displayOrder", displayOrder);
        body.put("enableStatus", enableStatus);
        body.put("version", version);
        return requestJson("PUT", "/v1/menus/" + menuId, body, token, idempotencyHeaders(idempotencyKey));
    }

    protected HttpResult updateMenuStatus(
            String token, String menuId, String enableStatus, Integer version, String idempotencyKey) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("enableStatus", enableStatus);
        body.put("version", version);
        return requestJson(
                "PUT", "/v1/menus/" + menuId + "/status", body, token, idempotencyHeaders(idempotencyKey));
    }

    protected HttpResult deleteMenu(String token, String menuId, String version, String idempotencyKey) {
        String path = version == null ? "/v1/menus/" + menuId : "/v1/menus/" + menuId + "?version=" + version;
        return requestJson("DELETE", path, null, token, idempotencyHeaders(idempotencyKey));
    }

    protected Map<String, String> idempotencyHeaders(String idempotencyKey) {
        Map<String, String> headers = new LinkedHashMap<>();
        if (idempotencyKey != null) {
            headers.put("Idempotency-Key", idempotencyKey);
        }
        return headers;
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
            return toHttpResult(response);
        } catch (IOException exception) {
            throw new IllegalStateException("HTTP " + method + " 请求失败: " + path, exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("HTTP " + method + " 请求被中断: " + path, exception);
        }
    }

    private HttpResult toHttpResult(HttpResponse<String> response) throws IOException {
        String rawBody = response.body() == null ? "" : response.body();
        return new HttpResult(
                response.statusCode(),
                rawBody.isBlank() ? objectMapper.nullNode() : objectMapper.readTree(rawBody),
                response.headers().map(),
                rawBody);
    }

    protected long createMenuAndGetId(
            String token,
            String parentId,
            String menuName,
            String menuType,
            String permissionCode,
            int displayOrder,
            String idempotencyKey) {
        HttpResult result = createMenu(
                token, parentId, menuName, menuType, permissionCode, displayOrder, null, idempotencyKey);
        assertThat(result.status()).as("创建响应 %s", result.rawBody()).isEqualTo(200);
        assertThat(result.body().path("code").asInt()).isZero();
        return Long.parseLong(result.body().path("data").path("menuId").asText());
    }

    protected long insertMenuRow(
            long parentId,
            String menuName,
            int menuType,
            String permissionCode,
            int displayOrder,
            int enableStatus,
            LocalDateTime createTime) {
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
            statement.setObject(7, createTime);
            statement.setObject(8, createTime);
            return statement;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    protected List<Map<String, Object>> operationLogs(long targetId, int operationType) {
        return jdbcTemplate.queryForList(
                "SELECT module_type, operation_type, target_type, target_id, target_name, result_status, "
                        + "change_before, change_after, extra_info, failure_reason, operator_id, operator_account, "
                        + "source_ip, operate_time FROM audit_operation_log WHERE module_type = ? "
                        + "AND operation_type = ? AND target_id = ? ORDER BY id",
                MODULE_MENU,
                operationType,
                String.valueOf(targetId));
    }

    protected List<Map<String, Object>> allMenuOperationLogs() {
        return jdbcTemplate.queryForList(
                "SELECT module_type, operation_type, target_type, target_id, target_name, result_status, "
                        + "change_before, change_after, extra_info, failure_reason, operator_id, operator_account, "
                        + "source_ip, operate_time FROM audit_operation_log WHERE module_type = ? ORDER BY id",
                MODULE_MENU);
    }

    protected int activeMenuCount() {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM menu_node WHERE is_deleted = 0", Integer.class);
        return count == null ? 0 : count;
    }

    protected JsonNode findNode(JsonNode nodes, String menuId) {
        if (nodes == null || !nodes.isArray()) {
            return null;
        }
        for (JsonNode node : nodes) {
            if (menuId.equals(node.path("menuId").asText())) {
                return node;
            }
            JsonNode found = findNode(node.path("children"), menuId);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    protected void assertApiError(HttpResult result, int status, int code, String message) {
        assertThat(result.status()).as("HTTP 状态 body=%s", result.rawBody()).isEqualTo(status);
        assertThat(result.body().path("code").asInt()).as("业务码 body=%s", result.rawBody()).isEqualTo(code);
        if (message != null) {
            assertThat(result.body().path("message").asText()).as("消息 body=%s", result.rawBody()).isEqualTo(message);
        }
        assertThat(result.body().path("data").isNull()).as("data 应为 null body=%s", result.rawBody()).isTrue();
    }

    protected void assertCreateMatrix(String admin1, String admin2, long dirId) {
        String key = "IDEM-MENU-029-CREATE";
        String parent = String.valueOf(dirId);
        HttpResult first = createMenu(admin1, parent, "菜单029", "MENU", "sys:menu:matrix029", 1, null, key);
        assertThat(first.status()).isEqualTo(200);
        String createdId = first.body().path("data").path("menuId").asText();
        HttpResult replay = createMenu(admin1, parent, "菜单029", "MENU", "sys:menu:matrix029", 1, null, key);
        assertSameResult(replay, first);
        assertThat(header(replay, "Idempotent-Replay")).isEqualTo("true");
        assertApiError(createMenu(admin1, parent, "菜单029改", "MENU", "sys:menu:matrix029", 1, null, key),
                409, 100006, "幂等键对应的请求参数不一致");
        assertApiError(createMenu(admin2, parent, "菜单029", "MENU", "sys:menu:matrix029", 1, null, key),
                409, 100006, "幂等键对应的请求参数不一致");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM menu_node WHERE parent_id = ? AND menu_name IN ('菜单029', '菜单029改') "
                        + "AND is_deleted = 0", Integer.class, dirId)).isEqualTo(1);
        assertThat(operationLogs(Long.parseLong(createdId), OP_CREATE).stream()
                .filter(row -> Integer.valueOf(RESULT_SUCCESS).equals(row.get("result_status"))).count())
                .isEqualTo(1);
    }

    protected void assertUpdateMatrix(String admin1, String admin2, long dirId) {
        String key = "IDEM-MENU-029-UPDATE";
        long menuId = insertMenuRow(dirId, "菜单029U", 2, "sys:menu:matrix029u", 1, 1, nowLocal());
        String parent = String.valueOf(dirId);
        String id = String.valueOf(menuId);
        HttpResult first = updateMenu(admin1, id, parent, "菜单029U改", "MENU", "sys:menu:matrix029u", 2,
                "ENABLED", 0, key);
        assertThat(first.status()).isEqualTo(200);
        HttpResult replay = updateMenu(admin1, id, parent, "菜单029U改", "MENU", "sys:menu:matrix029u", 2,
                "ENABLED", 0, key);
        assertSameResult(replay, first);
        assertThat(header(replay, "Idempotent-Replay")).isEqualTo("true");
        assertApiError(updateMenu(admin1, id, parent, "菜单029U改", "MENU", "sys:menu:matrix029u", 3,
                "ENABLED", 0, key), 409, 100006, "幂等键对应的请求参数不一致");
        assertApiError(updateMenu(admin2, id, parent, "菜单029U改", "MENU", "sys:menu:matrix029u", 2,
                "ENABLED", 0, key), 409, 100006, "幂等键对应的请求参数不一致");
        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT menu_name, display_order, version FROM menu_node WHERE id = ?", menuId);
        assertThat(String.valueOf(row.get("menu_name"))).isEqualTo("菜单029U改");
        assertThat(((Number) row.get("display_order")).intValue()).isEqualTo(2);
        assertThat(((Number) row.get("version")).intValue()).isEqualTo(1);
        assertThat(operationLogs(menuId, OP_UPDATE).stream()
                .filter(row2 -> Integer.valueOf(RESULT_SUCCESS).equals(row2.get("result_status"))).count())
                .isEqualTo(1);
    }

    protected void assertStatusMatrix(String admin1, String admin2, long dirId) {
        String key = "IDEM-MENU-029-STATUS";
        long menuId = insertMenuRow(dirId, "菜单029S", 2, "sys:menu:matrix029s", 1, 1, nowLocal());
        String id = String.valueOf(menuId);
        HttpResult first = updateMenuStatus(admin1, id, "DISABLED", 0, key);
        assertThat(first.status()).isEqualTo(200);
        HttpResult replay = updateMenuStatus(admin1, id, "DISABLED", 0, key);
        assertSameResult(replay, first);
        assertThat(header(replay, "Idempotent-Replay")).isEqualTo("true");
        assertApiError(updateMenuStatus(admin1, id, "ENABLED", 0, key),
                409, 100006, "幂等键对应的请求参数不一致");
        assertApiError(updateMenuStatus(admin2, id, "DISABLED", 0, key),
                409, 100006, "幂等键对应的请求参数不一致");
        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT enable_status, version FROM menu_node WHERE id = ?", menuId);
        assertThat(((Number) row.get("enable_status")).intValue()).isEqualTo(2);
        assertThat(((Number) row.get("version")).intValue()).isEqualTo(1);
        assertThat(operationLogs(menuId, OP_DISABLE).stream()
                .filter(row2 -> Integer.valueOf(RESULT_SUCCESS).equals(row2.get("result_status"))).count())
                .isEqualTo(1);
    }

    protected void assertDeleteMatrix(String admin1, String admin2, long dirId) {
        String key = "IDEM-MENU-029-DELETE";
        long menuId = insertMenuRow(dirId, "菜单029D", 2, "sys:menu:matrix029d", 1, 1, nowLocal());
        String id = String.valueOf(menuId);
        HttpResult first = deleteMenu(admin1, id, "0", key);
        assertThat(first.status()).isEqualTo(200);
        assertThat(first.body().path("data").path("affectedRoleCount").asInt()).isZero();
        HttpResult replay = deleteMenu(admin1, id, "0", key);
        assertSameResult(replay, first);
        assertThat(header(replay, "Idempotent-Replay")).isEqualTo("true");
        assertApiError(deleteMenu(admin1, id, "1", key), 409, 100006, "幂等键对应的请求参数不一致");
        assertApiError(deleteMenu(admin2, id, "0", key), 409, 100006, "幂等键对应的请求参数不一致");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM menu_node WHERE id = ? AND is_deleted = 1 AND delete_token = id",
                Integer.class, menuId)).isEqualTo(1);
        assertThat(operationLogs(menuId, OP_DELETE).stream()
                .filter(row -> Integer.valueOf(RESULT_SUCCESS).equals(row.get("result_status"))).count())
                .isEqualTo(1);
    }

    protected void assertSameResult(HttpResult replay, HttpResult first) {
        assertThat(replay.status()).isEqualTo(first.status());
        assertThat(replay.body().path("code").asInt()).isEqualTo(first.body().path("code").asInt());
        assertThat(replay.body().path("message").asText()).isEqualTo(first.body().path("message").asText());
        assertThat(replay.body().path("data")).isEqualTo(first.body().path("data"));
    }
}
