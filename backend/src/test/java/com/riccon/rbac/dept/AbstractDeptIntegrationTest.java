package com.riccon.rbac.dept;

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
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.support.GeneratedKeyHolder;

import com.riccon.rbac.platform.AbstractIntegrationTest;
import com.riccon.rbac.platform.AbstractIntegrationTest.HttpResult;

/**
 * 部门模块集成测试公共夹具：登录获取令牌、按权限授予菜单权限、通用 HTTP JSON 调用与审计查询。
 */
public abstract class AbstractDeptIntegrationTest extends AbstractIntegrationTest {

    protected static final String PERMISSION_LIST = "sys:dept:list";
    protected static final String PERMISSION_CREATE = "sys:dept:create";
    protected static final String PERMISSION_UPDATE = "sys:dept:update";
    protected static final String PERMISSION_DELETE = "sys:dept:delete";
    protected static final String ROOT_DEPT_ID = "1";

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    protected String loginAs(String loginAccount, String... permissionCodes) {
        String password = newTestPassword();
        long userId = seedEnabledUser(loginAccount, loginAccount + "_NAME", password);
        if (permissionCodes.length > 0) {
            grantPermissions(userId, "ROLE_" + loginAccount.toUpperCase(), permissionCodes);
        }
        String captchaId = issueCaptchaData().path("captchaId").asText();
        HttpResult result = login(loginAccount, password, captchaId, FIXED_CAPTCHA_CODE);
        assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().path("code").asInt()).isZero();
        return result.body().path("data").path("token").asText();
    }

    protected long seedUserWithPermissions(String loginAccount, String... permissionCodes) {
        String password = newTestPassword();
        long userId = seedEnabledUser(loginAccount, loginAccount + "_NAME", password);
        if (permissionCodes.length > 0) {
            grantPermissions(userId, "ROLE_" + loginAccount.toUpperCase(), permissionCodes);
        }
        return userId;
    }

    protected void grantPermissions(long userId, String roleCode, String... permissionCodes) {
        long roleId = seedRole(roleCode);
        for (int index = 0; index < permissionCodes.length; index++) {
            String permissionCode = permissionCodes[index];
            List<Long> existingIds = jdbcTemplate.queryForList(
                    "SELECT id FROM menu_node WHERE permission_code = ? AND is_deleted = 0 LIMIT 1",
                    Long.class,
                    permissionCode);
            long menuId = existingIds.isEmpty()
                    ? seedMenu(roleCode + "_" + permissionCode + "_" + index, permissionCode)
                    : existingIds.get(0);
            jdbcTemplate.update("INSERT INTO role_menu (role_id, menu_id) VALUES (?, ?)", roleId, menuId);
        }
        jdbcTemplate.update("INSERT INTO user_role (user_id, role_id) VALUES (?, ?)", userId, roleId);
    }

    private long seedRole(String roleCode) {
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO role_info (role_name, role_code, enable_status, data_scope_type, is_builtin) "
                            + "VALUES (?, ?, 1, 1, 0)",
                    Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, roleCode + "_NAME");
            statement.setString(2, roleCode);
            return statement;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    private long seedMenu(String menuName, String permissionCode) {
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO menu_node (parent_id, menu_name, menu_type, permission_code, display_order, "
                            + "enable_status) VALUES (0, ?, 2, ?, 1, 1)",
                    Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, menuName);
            statement.setString(2, permissionCode);
            return statement;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    protected HttpResult getDepts(String token) {
        return requestJson("GET", "/v1/depts", null, token, null);
    }

    protected HttpResult createDept(
            String token, String parentId, String deptName, Integer displayOrder, String remark, String idempotencyKey) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("parentId", parentId);
        body.put("deptName", deptName);
        body.put("displayOrder", displayOrder);
        if (remark != null) {
            body.put("remark", remark);
        }
        return requestJson("POST", "/v1/depts", body, token, idempotencyHeaders(idempotencyKey));
    }

    protected HttpResult updateDept(
            String token,
            String deptId,
            String parentId,
            String deptName,
            Integer displayOrder,
            String remark,
            Integer version,
            String idempotencyKey) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("parentId", parentId);
        body.put("deptName", deptName);
        body.put("displayOrder", displayOrder);
        if (remark != null) {
            body.put("remark", remark);
        }
        if (version != null) {
            body.put("version", version);
        }
        return requestJson("PUT", "/v1/depts/" + deptId, body, token, idempotencyHeaders(idempotencyKey));
    }

    protected HttpResult deleteDept(String token, String deptId, String version, String idempotencyKey) {
        String path = version == null ? "/v1/depts/" + deptId : "/v1/depts/" + deptId + "?version=" + version;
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

    protected long createDeptAndGetId(String token, String parentId, String deptName, int displayOrder, String key) {
        HttpResult result = createDept(token, parentId, deptName, displayOrder, "", key);
        assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().path("code").asInt()).isZero();
        return Long.parseLong(result.body().path("data").path("deptId").asText());
    }

    protected List<Map<String, Object>> operationLogs(long targetId, int operationType) {
        return jdbcTemplate.queryForList(
                "SELECT module_type, operation_type, target_type, target_id, target_name, result_status, "
                        + "change_before, change_after, extra_info, failure_reason, operator_id, operator_account, "
                        + "source_ip FROM audit_operation_log WHERE module_type = 5 AND operation_type = ? "
                        + "AND target_id = ? ORDER BY id",
                operationType,
                String.valueOf(targetId));
    }

    protected List<Map<String, Object>> allDeptOperationLogs(int operationType) {
        return jdbcTemplate.queryForList(
                "SELECT module_type, operation_type, target_type, target_id, target_name, result_status, "
                        + "change_before, change_after, extra_info, failure_reason, operator_id, operator_account, "
                        + "source_ip FROM audit_operation_log WHERE module_type = 5 AND operation_type = ? "
                        + "ORDER BY id",
                operationType);
    }

    protected int activeDeptCount() {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM dept_node WHERE is_deleted = 0", Integer.class);
        return count == null ? 0 : count;
    }

    protected void assertApiError(HttpResult result, int status, int code, String message) {
        assertThat(result.status()).as("HTTP 状态 body=%s", result.rawBody()).isEqualTo(status);
        assertThat(result.body().path("code").asInt()).as("业务码 body=%s", result.rawBody()).isEqualTo(code);
        assertThat(result.body().path("message").asText()).isEqualTo(message);
        assertThat(result.body().path("data").isNull()).isTrue();
    }

    protected long insertDeptRow(
            long parentId, String deptName, int displayOrder, String remark, boolean root, LocalDateTime createTime) {
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO dept_node (parent_id, dept_name, display_order, remark, is_root, version, "
                            + "is_deleted, delete_token, create_time, update_time) "
                            + "VALUES (?, ?, ?, ?, ?, 0, 0, 0, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            statement.setLong(1, parentId);
            statement.setString(2, deptName);
            statement.setInt(3, displayOrder);
            statement.setString(4, remark);
            statement.setInt(5, root ? 1 : 0);
            statement.setObject(6, createTime);
            statement.setObject(7, createTime);
            return statement;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }
}
