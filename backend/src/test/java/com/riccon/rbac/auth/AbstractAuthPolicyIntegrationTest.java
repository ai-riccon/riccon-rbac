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
import java.util.Map;

import com.riccon.rbac.platform.AbstractIntegrationTest.HttpResult;

import tools.jackson.databind.JsonNode;

/**
 * 安全策略集成测试公共夹具：管理员登录、9 项策略请求体构造与 PUT/GET 接口调用。
 */
abstract class AbstractAuthPolicyIntegrationTest extends AbstractAuthSessionIntegrationTest {

    protected static final String POLICY_PATH = "/v1/auth/security-policy";
    protected static final String PERMISSION_VIEW = "sys:security-policy:view";
    protected static final String PERMISSION_UPDATE = "sys:security-policy:update";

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
}
