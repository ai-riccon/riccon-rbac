package com.riccon.rbac.config.dict;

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

/**
 * 字典模块集成测试夹具：准备字典权限用户、字典类型/字典项数据，提供 HTTP 调用与操作审计查询。
 */
public abstract class AbstractDictIntegrationTest extends AbstractIntegrationTest {

    protected static final String PERMISSION_LIST = "sys:dict:list";
    protected static final String PERMISSION_CREATE = "sys:dict:create";
    protected static final String PERMISSION_UPDATE = "sys:dict:update";
    protected static final String PERMISSION_DELETE = "sys:dict:delete";
    protected static final String PERMISSION_READ = "sys:dict:read";
    protected static final String PERMISSION_AUDIT_QUERY = "sys:audit:query";
    protected static final int MODULE_CONFIG = 6;
    protected static final int TARGET_DICT_TYPE = 5;
    protected static final int TARGET_DICT_ITEM = 6;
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
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO menu_node (parent_id, menu_name, menu_type, permission_code, display_order, "
                            + "enable_status, version, is_deleted, delete_token, create_time, update_time) "
                            + "VALUES (?, ?, ?, ?, 1, ?, 0, 0, 0, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            statement.setLong(1, parentId);
            statement.setString(2, menuName);
            statement.setInt(3, menuType);
            if (permissionCode == null) {
                statement.setNull(4, Types.VARCHAR);
            } else {
                statement.setString(4, permissionCode);
            }
            statement.setInt(5, enableStatus);
            statement.setObject(6, nowLocal());
            statement.setObject(7, nowLocal());
            return statement;
        }, keyHolder);
        return keyHolder.getKey().longValue();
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
        return seedMenuRow(0L, loginAccount + "_" + index, 2, permissionCode, 1);
    }

    protected void assignUserRole(long userId, long roleId) {
        jdbcTemplate.update("INSERT INTO user_role (user_id, role_id) VALUES (?, ?)", userId, roleId);
    }

    protected long seedDictType(String dictCode, String dictName, int enableStatus) {
        return seedDictType(dictCode, dictName, enableStatus, "", 0, nowLocal());
    }

    protected long seedDictType(
            String dictCode, String dictName, int enableStatus, String remark, int version, LocalDateTime createTime) {
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO config_dict_type (dict_code, dict_name, enable_status, remark, version, "
                            + "is_deleted, delete_token, create_time, update_time) "
                            + "VALUES (?, ?, ?, ?, ?, 0, 0, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, dictCode);
            statement.setString(2, dictName);
            statement.setInt(3, enableStatus);
            statement.setString(4, remark);
            statement.setInt(5, version);
            statement.setObject(6, createTime);
            statement.setObject(7, createTime);
            return statement;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    protected long seedDictItem(
            long dictTypeId, String itemValue, String itemLabel, int displayOrder, int enableStatus) {
        return seedDictItem(dictTypeId, itemValue, itemLabel, displayOrder, enableStatus, 0, nowLocal());
    }

    protected long seedDictItem(
            long dictTypeId,
            String itemValue,
            String itemLabel,
            int displayOrder,
            int enableStatus,
            int version,
            LocalDateTime createTime) {
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO config_dict_item (dict_type_id, item_value, item_label, display_order, "
                            + "enable_status, version, is_deleted, delete_token, create_time, update_time) "
                            + "VALUES (?, ?, ?, ?, ?, ?, 0, 0, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            statement.setLong(1, dictTypeId);
            statement.setString(2, itemValue);
            statement.setString(3, itemLabel);
            statement.setInt(4, displayOrder);
            statement.setInt(5, enableStatus);
            statement.setInt(6, version);
            statement.setObject(7, createTime);
            statement.setObject(8, createTime);
            return statement;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    protected HttpResult getDictTypes(String token, String query) {
        String path = query == null || query.isBlank() ? "/v1/dict-types" : "/v1/dict-types?" + query;
        return requestJson("GET", path, null, token, null);
    }

    protected HttpResult getDictTypeDetail(String token, String dictTypeId) {
        return requestJson("GET", "/v1/dict-types/" + dictTypeId, null, token, null);
    }

    protected HttpResult createDictType(String token, Object body, String idempotencyKey) {
        return requestJson("POST", "/v1/dict-types", body, token, idempotencyHeaders(idempotencyKey));
    }

    protected HttpResult updateDictType(
            String token, String dictTypeId, Object body, String idempotencyKey) {
        return requestJson("PUT", "/v1/dict-types/" + dictTypeId, body, token, idempotencyHeaders(idempotencyKey));
    }

    protected HttpResult deleteDictType(
            String token, String dictTypeId, Object version, String idempotencyKey) {
        String path = version == null
                ? "/v1/dict-types/" + dictTypeId
                : "/v1/dict-types/" + dictTypeId + "?version=" + version;
        return requestJson("DELETE", path, null, token, idempotencyHeaders(idempotencyKey));
    }

    protected HttpResult listDictItems(String token, String dictTypeId, String query) {
        String path = query == null || query.isBlank()
                ? "/v1/dict-types/" + dictTypeId + "/items"
                : "/v1/dict-types/" + dictTypeId + "/items?" + query;
        return requestJson("GET", path, null, token, null);
    }

    protected HttpResult createDictItem(
            String token, String dictTypeId, Object body, String idempotencyKey) {
        return requestJson(
                "POST", "/v1/dict-types/" + dictTypeId + "/items", body, token, idempotencyHeaders(idempotencyKey));
    }

    protected HttpResult updateDictItem(
            String token, String dictItemId, Object body, String idempotencyKey) {
        return requestJson("PUT", "/v1/dict-items/" + dictItemId, body, token, idempotencyHeaders(idempotencyKey));
    }

    protected HttpResult deleteDictItem(
            String token, String dictItemId, Object version, String idempotencyKey) {
        String path = version == null
                ? "/v1/dict-items/" + dictItemId
                : "/v1/dict-items/" + dictItemId + "?version=" + version;
        return requestJson("DELETE", path, null, token, idempotencyHeaders(idempotencyKey));
    }

    protected HttpResult getEnabledDictItems(String token, String dictTypeCode, String query) {
        String path = query == null || query.isBlank()
                ? "/v1/dictionaries/" + dictTypeCode + "/items"
                : "/v1/dictionaries/" + dictTypeCode + "/items?" + query;
        return requestJson("GET", path, null, token, null);
    }

    protected HttpResult getOperationLogs(String token, String query) {
        String path = query == null || query.isBlank()
                ? "/v1/audit/operation-logs"
                : "/v1/audit/operation-logs?" + query;
        return requestJson("GET", path, null, token, null);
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
            throw new IllegalStateException("HTTP " + method + " 调用失败: " + path, exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("HTTP " + method + " 调用被中断: " + path, exception);
        }
    }

    protected List<Map<String, Object>> operationLogs(int targetType, long targetId, int operationType) {
        return jdbcTemplate.queryForList(
                "SELECT module_type, operation_type, target_type, target_id, target_name, result_status, "
                        + "change_before, change_after, failure_reason, operator_account, source_ip, operate_time "
                        + "FROM audit_operation_log WHERE module_type = ? AND target_type = ? "
                        + "AND operation_type = ? AND target_id = ? ORDER BY id",
                MODULE_CONFIG,
                targetType,
                operationType,
                String.valueOf(targetId));
    }

    protected List<Map<String, Object>> allModuleOperationLogs() {
        return jdbcTemplate.queryForList(
                "SELECT id, module_type, operation_type, target_type, target_id, target_name, result_status, "
                        + "change_before, change_after, failure_reason, operator_account, source_ip, operate_time "
                        + "FROM audit_operation_log WHERE module_type = ? ORDER BY id",
                MODULE_CONFIG);
    }

    protected int successAuditCount(int targetType, long targetId, int operationType) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_operation_log WHERE module_type = ? AND target_type = ? "
                        + "AND operation_type = ? AND target_id = ? AND result_status = ?",
                Integer.class,
                MODULE_CONFIG,
                targetType,
                operationType,
                String.valueOf(targetId),
                RESULT_SUCCESS);
        return count == null ? 0 : count;
    }

    protected Map<String, Object> dictTypeRow(long dictTypeId) {
        return jdbcTemplate.queryForMap("SELECT * FROM config_dict_type WHERE id = ?", dictTypeId);
    }

    protected Map<String, Object> dictItemRow(long dictItemId) {
        return jdbcTemplate.queryForMap("SELECT * FROM config_dict_item WHERE id = ?", dictItemId);
    }

    protected int activeDictTypeCount() {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM config_dict_type WHERE is_deleted = 0", Integer.class);
        return count == null ? 0 : count;
    }

    protected int activeDictItemCount(long dictTypeId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM config_dict_item WHERE dict_type_id = ? AND is_deleted = 0",
                Integer.class,
                dictTypeId);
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

    public String idempotentReplayHeader(HttpResult result) {
        return header(result, "Idempotent-Replay");
    }

    protected void assertSameResult(HttpResult replay, HttpResult first) {
        assertThat(replay.status()).isEqualTo(first.status());
        assertThat(replay.body().path("code").asInt()).isEqualTo(first.body().path("code").asInt());
        assertThat(replay.body().path("message").asText()).isEqualTo(first.body().path("message").asText());
        assertThat(replay.body().path("data")).isEqualTo(first.body().path("data"));
    }
}
