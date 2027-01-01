package com.riccon.rbac.auth;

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
import java.util.Map;

import org.springframework.jdbc.support.GeneratedKeyHolder;

import com.riccon.rbac.platform.AbstractIntegrationTest;

/**
 * 认证与会话集成测试公共夹具：权限数据准备、登录令牌获取与带自定义请求头的 JSON 调用。
 */
abstract class AbstractAuthSessionIntegrationTest extends AbstractIntegrationTest {

    private static final HttpClient AUTH_HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    protected String loginAndGetToken(String loginAccount, String password) {
        String captchaId = issueCaptchaData().path("captchaId").asText();
        HttpResult result = login(loginAccount, password, captchaId, FIXED_CAPTCHA_CODE);
        assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().path("code").asInt()).isZero();
        return result.body().path("data").path("token").asText();
    }

    protected String loginAndGetTokenAt(String loginAccount, String password, Duration advanceBeforeLogin) {
        clock.advance(advanceBeforeLogin);
        return loginAndGetToken(loginAccount, password);
    }

    protected long seedRole(String roleCode) {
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

    protected long seedMenu(long parentId, String menuName, int menuType, String permissionCode, int enableStatus) {
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO menu_node (parent_id, menu_name, menu_type, permission_code, display_order, "
                            + "enable_status) VALUES (?, ?, ?, ?, 1, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            statement.setLong(1, parentId);
            statement.setString(2, menuName);
            statement.setInt(3, menuType);
            statement.setString(4, permissionCode);
            statement.setInt(5, enableStatus);
            return statement;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    protected void assignPermission(long userId, long roleId, long menuId) {
        jdbcTemplate.update("INSERT INTO role_menu (role_id, menu_id) VALUES (?, ?)", roleId, menuId);
        jdbcTemplate.update("INSERT INTO user_role (user_id, role_id) VALUES (?, ?)", userId, roleId);
    }

    protected void grantPermissions(long userId, String roleCode, String... permissionCodes) {
        long roleId = seedRole(roleCode);
        for (int index = 0; index < permissionCodes.length; index++) {
            String permissionCode = permissionCodes[index];
            java.util.List<Long> existingIds = jdbcTemplate.queryForList(
                    "SELECT id FROM menu_node WHERE permission_code = ? AND is_deleted = 0 LIMIT 1",
                    Long.class,
                    permissionCode);
            long menuId = existingIds.isEmpty()
                    ? seedMenu(0L, roleCode + "_" + permissionCode + "_" + index, 2, permissionCode, 1)
                    : existingIds.get(0);
            assignPermission(userId, roleId, menuId);
        }
    }

    protected HttpResult postJsonWithHeaders(
            String path, Object body, String token, Map<String, String> extraHeaders) {
        try {
            String json = body == null ? "" : objectMapper.writeValueAsString(body);
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl() + path))
                    .timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "application/json")
                    .POST(body == null
                            ? HttpRequest.BodyPublishers.noBody()
                            : HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8));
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
            HttpResponse<String> response = AUTH_HTTP_CLIENT.send(
                    builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            return toResult(response);
        } catch (IOException exception) {
            throw new IllegalStateException("HTTP POST 请求失败: " + path, exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("HTTP POST 请求被中断: " + path, exception);
        }
    }

    protected HttpResult getJsonWithHeaders(String path, String token, Map<String, String> extraHeaders) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl() + path))
                    .timeout(Duration.ofSeconds(15))
                    .GET();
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
            HttpResponse<String> response = AUTH_HTTP_CLIENT.send(
                    builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            return toResult(response);
        } catch (IOException exception) {
            throw new IllegalStateException("HTTP GET 请求失败: " + path, exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("HTTP GET 请求被中断: " + path, exception);
        }
    }

    private HttpResult toResult(HttpResponse<String> response) throws IOException {
        String rawBody = response.body() == null ? "" : response.body();
        return new HttpResult(
                response.statusCode(),
                rawBody.isBlank() ? objectMapper.nullNode() : objectMapper.readTree(rawBody),
                response.headers().map(),
                rawBody);
    }
}
