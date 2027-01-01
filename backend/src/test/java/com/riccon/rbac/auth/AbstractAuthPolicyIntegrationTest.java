package com.riccon.rbac.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;

import com.riccon.rbac.platform.AbstractIntegrationTest.HttpResult;
import com.riccon.rbac.user.api.SystemInitializationApi;

import tools.jackson.databind.JsonNode;

/**
 * 安全策略、密码策略与修改本人密码集成测试公共夹具：管理员登录、策略请求体、用户/角色种子与接口调用。
 */
abstract class AbstractAuthPolicyIntegrationTest extends AbstractAuthSessionIntegrationTest {

    protected static final String POLICY_PATH = "/v1/auth/security-policy";
    protected static final String PASSWORD_CHANGE_PATH = "/v1/auth/password/change";
    protected static final String PERMISSION_VIEW = "sys:security-policy:view";
    protected static final String PERMISSION_UPDATE = "sys:security-policy:update";
    protected static final String PERM_CREATE = "sys:user:create";
    protected static final String PERM_LIST = "sys:user:list";
    protected static final String PERM_RESET = "sys:user:reset-password";
    protected static final String PASSWORD_CHANGE_PERMISSION = "sys:user:list";

    @Autowired
    protected SystemInitializationApi systemInitializationApi;

    private static final HttpClient POLICY_HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    protected Map<String, Object> defaultPolicyBody(int version) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("passwordMinLength", 8);
        body.put("passwordMaxLength", 20);
        body.put("passwordRequiredCategories", 3);
        body.put("passwordExpireDays", 90);
        body.put("sessionIdleMinutes", 30);
        body.put("sessionAbsoluteHours", 8);
        body.put("captchaExpireMinutes", 5);
        body.put("loginFailThreshold", 5);
        body.put("loginLockMinutes", 15);
        body.put("version", version);
        return body;
    }

    protected Map<String, Object> policyBody(
            int passwordMinLength,
            int passwordMaxLength,
            int passwordRequiredCategories,
            int passwordExpireDays,
            int sessionIdleMinutes,
            int sessionAbsoluteHours,
            int captchaExpireMinutes,
            int loginFailThreshold,
            int loginLockMinutes,
            int version) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("passwordMinLength", passwordMinLength);
        body.put("passwordMaxLength", passwordMaxLength);
        body.put("passwordRequiredCategories", passwordRequiredCategories);
        body.put("passwordExpireDays", passwordExpireDays);
        body.put("sessionIdleMinutes", sessionIdleMinutes);
        body.put("sessionAbsoluteHours", sessionAbsoluteHours);
        body.put("captchaExpireMinutes", captchaExpireMinutes);
        body.put("loginFailThreshold", loginFailThreshold);
        body.put("loginLockMinutes", loginLockMinutes);
        body.put("version", version);
        return body;
    }

    protected String loginWithPermissions(String loginAccount, String... permissionCodes) {
        String password = newTestPassword();
        long userId = seedEnabledUser(loginAccount, loginAccount + "_NAME", password);
        for (int index = 0; index < permissionCodes.length; index++) {
            grantPermissions(
                    userId,
                    "ROLE_" + loginAccount.toUpperCase() + "_" + index,
                    permissionCodes[index]);
        }
        return loginAndGetToken(loginAccount, password);
    }

    protected HttpResult getSecurityPolicy(String token) {
        return getJsonWithHeaders(POLICY_PATH, token, null);
    }

    protected HttpResult putSecurityPolicy(String token, Map<String, Object> body, String idempotencyKey) {
        Map<String, String> headers = new LinkedHashMap<>();
        if (idempotencyKey != null) {
            headers.put("Idempotency-Key", idempotencyKey);
        }
        return putJsonWithHeaders(POLICY_PATH, body, token, headers);
    }

    protected HttpResult putJsonWithHeaders(
            String path, Object body, String token, Map<String, String> extraHeaders) {
        try {
            String json = body == null ? "" : objectMapper.writeValueAsString(body);
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl() + path))
                    .timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "application/json")
                    .PUT(body == null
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
            HttpResponse<String> response = POLICY_HTTP_CLIENT.send(
                    builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            String rawBody = response.body() == null ? "" : response.body();
            return new HttpResult(
                    response.statusCode(),
                    rawBody.isBlank() ? objectMapper.nullNode() : objectMapper.readTree(rawBody),
                    response.headers().map(),
                    rawBody);
        } catch (IOException exception) {
            throw new IllegalStateException("HTTP PUT 请求失败: " + path, exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("HTTP PUT 请求被中断: " + path, exception);
        }
    }

    protected int policyRowCount() {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM auth_security_policy", Integer.class);
    }

    protected int operationAuditCount(int operationType, int resultStatus) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_operation_log WHERE module_type = 1 AND operation_type = ? "
                        + "AND result_status = ?",
                Integer.class, operationType, resultStatus);
    }

    protected void assertDefaultPolicyData(JsonNode data, int expectedVersion) {
        assertThat(data.path("passwordMinLength").asInt()).isEqualTo(8);
        assertThat(data.path("passwordMaxLength").asInt()).isEqualTo(20);
        assertThat(data.path("passwordRequiredCategories").asInt()).isEqualTo(3);
        assertThat(data.path("passwordExpireDays").asInt()).isEqualTo(90);
        assertThat(data.path("sessionIdleMinutes").asInt()).isEqualTo(30);
        assertThat(data.path("sessionAbsoluteHours").asInt()).isEqualTo(8);
        assertThat(data.path("captchaExpireMinutes").asInt()).isEqualTo(5);
        assertThat(data.path("loginFailThreshold").asInt()).isEqualTo(5);
        assertThat(data.path("loginLockMinutes").asInt()).isEqualTo(15);
        assertThat(data.path("version").asInt()).isEqualTo(expectedVersion);
    }

    protected HttpResult loginWithCaptcha(String loginAccount, String password) {
        String captchaId = issueCaptchaData().path("captchaId").asText();
        return login(loginAccount, password, captchaId, FIXED_CAPTCHA_CODE);
    }

    protected String loginTokenWithCaptcha(String loginAccount, String password) {
        HttpResult result = loginWithCaptcha(loginAccount, password);
        assertThat(result.status()).as("登录状态 body=%s", result.rawBody()).isEqualTo(200);
        assertThat(result.body().path("code").asInt()).isZero();
        return result.body().path("data").path("token").asText();
    }

    protected long seedUserWithPermissions(
            String loginAccount, String realName, String password, String... permissionCodes) {
        long userId = seedEnabledUser(loginAccount, realName, password);
        for (int index = 0; index < permissionCodes.length; index++) {
            grantPermissions(
                    userId,
                    "ROLE_" + loginAccount.toUpperCase() + "_" + index,
                    permissionCodes[index]);
        }
        return userId;
    }

    protected long seedAssignableRole(String roleCode, String... permissionCodes) {
        long roleId = seedRole(roleCode);
        for (int index = 0; index < permissionCodes.length; index++) {
            String permissionCode = permissionCodes[index];
            List<Long> existingIds = jdbcTemplate.queryForList(
                    "SELECT id FROM menu_node WHERE permission_code = ? AND is_deleted = 0 LIMIT 1",
                    Long.class,
                    permissionCode);
            long menuId = existingIds.isEmpty()
                    ? seedMenu(0L, roleCode + "_" + permissionCode + "_" + index, 2, permissionCode, 1)
                    : existingIds.get(0);
            jdbcTemplate.update("INSERT INTO role_menu (role_id, menu_id) VALUES (?, ?)", roleId, menuId);
        }
        return roleId;
    }

    protected Map<String, Object> createUserBody(
            String loginAccount, String realName, String deptId, List<String> roleIds, String initialPassword) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("loginAccount", loginAccount);
        body.put("realName", realName);
        body.put("deptId", deptId);
        body.put("roleIds", roleIds);
        body.put("initialPassword", initialPassword);
        return body;
    }

    protected Map<String, String> idempotencyHeaders(String idempotencyKey) {
        Map<String, String> headers = new LinkedHashMap<>();
        if (idempotencyKey != null) {
            headers.put("Idempotency-Key", idempotencyKey);
        }
        return headers;
    }

    protected HttpResult createUserAs(String token, Map<String, Object> body, String idempotencyKey) {
        return postJsonWithHeaders("/v1/users", body, token, idempotencyHeaders(idempotencyKey));
    }

    protected HttpResult resetUserPasswordAs(
            String token, long userId, String newPassword, int version, String idempotencyKey) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("newPassword", newPassword);
        body.put("version", version);
        return postJsonWithHeaders(
                "/v1/users/" + userId + "/password-reset", body, token, idempotencyHeaders(idempotencyKey));
    }

    protected Map<String, Object> changePasswordBody(
            String oldPassword, String newPassword, String confirmPassword) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("oldPassword", oldPassword);
        body.put("newPassword", newPassword);
        body.put("confirmPassword", confirmPassword);
        return body;
    }

    protected HttpResult changePasswordAs(
            String token, String oldPassword, String newPassword, String confirmPassword, String idempotencyKey) {
        return postJsonWithHeaders(
                PASSWORD_CHANGE_PATH,
                changePasswordBody(oldPassword, newPassword, confirmPassword),
                token,
                idempotencyHeaders(idempotencyKey));
    }
}
