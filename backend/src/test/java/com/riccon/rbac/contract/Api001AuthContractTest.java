package com.riccon.rbac.contract;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

/**
 * API-RBAC-001 认证接口文档与 OpenAPI 3.1 契约一致性测试。
 */
class Api001AuthContractTest {

    private static final String DOC_REL = "docs/design/rbac/rbac-api-001-auth-revised-v2.md";
    private static final String OPENAPI_REL = "docs/design/rbac/rbac-api-001-auth-revised-v2.openapi.yaml";

    @Test
    @Tag("AC-AUTH-01-05")
    void openapiMatchesApiDoc() throws IOException {
        Path repoRoot = locateRepoRoot();
        String docText = Files.readString(repoRoot.resolve(DOC_REL), StandardCharsets.UTF_8);
        String openApiText = Files.readString(repoRoot.resolve(OPENAPI_REL), StandardCharsets.UTF_8);
        Map<String, Object> openApi = new Yaml().load(openApiText);

        Map<String, Object> info = asMap(openApi.get("info"));
        assertThat(openApi.get("openapi")).isEqualTo("3.1.0");
        assertThat(info.get("version")).isEqualTo("1.2.0");
        assertThat(info.get("x-api-doc")).isEqualTo(DOC_REL);
        assertThat(asList(info.get("x-envelope-fields")))
                .containsExactly("code", "message", "data", "traceId");
        assertThat(asList(info.get("x-forbidden-aliases")))
                .contains("trace_id", "requestId", "x-request-id");
        assertPathsAndOperations(openApi, docText);
        assertCaptchaContract(openApi, docText);
        assertLoginContract(openApi, docText);
        assertSchemas(openApi);
    }

    private void assertPathsAndOperations(Map<String, Object> openApi, String docText) {
        Map<String, Object> paths = asMap(openApi.get("paths"));
        Map<String, Object> captchaOperation = asMap(asMap(paths.get("/v1/auth/captcha")).get("post"));
        Map<String, Object> loginOperation = asMap(asMap(paths.get("/v1/auth/login")).get("post"));

        assertThat(captchaOperation.get("operationId")).isEqualTo("createCaptcha");
        assertThat(loginOperation.get("operationId")).isEqualTo("login");
        assertThat(captchaOperation.get("x-idempotent")).isEqualTo(false);
        assertThat(loginOperation.get("x-idempotent")).isEqualTo(false);
        assertThat(asList(captchaOperation.get("security"))).isEmpty();
        assertThat(asList(loginOperation.get("security"))).isEmpty();
        assertThat(docText).contains("API-RBAC-001-01", "API-RBAC-001-02", "POST /v1/auth/captcha",
                "POST /v1/auth/login", "createCaptcha", "login");
        assertThat(docText).contains("100001", "100007", "100500", "110001", "110002", "110003", "110004", "110005");
    }

    private void assertCaptchaContract(Map<String, Object> openApi, String docText) {
        Map<String, Object> operation = asMap(asMap(asMap(openApi.get("paths")).get("/v1/auth/captcha")).get("post"));
        List<Integer> errorCodes = asIntList(operation.get("x-error-codes"));
        assertThat(errorCodes).containsExactlyInAnyOrder(100007, 100500, 110005);
        assertThat(docText).contains("POST /v1/auth/captcha", "CaptchaResponse", "captchaId", "imageBase64",
                "expireSeconds");
    }

    private void assertLoginContract(Map<String, Object> openApi, String docText) {
        Map<String, Object> operation = asMap(asMap(asMap(openApi.get("paths")).get("/v1/auth/login")).get("post"));
        List<Integer> errorCodes = asIntList(operation.get("x-error-codes"));
        assertThat(errorCodes).containsExactlyInAnyOrder(100001, 100007, 100500, 110001, 110002, 110003, 110004, 110005);
        Map<String, Object> responses = asMap(operation.get("responses"));
        assertThat(responses).containsKeys("200", "400", "401", "429", "500");
        assertThat(docText).contains("LoginRequest", "LoginResponse", "LoginUser", "loginAccount", "password",
                "captchaId", "captchaCode", "token", "expiresAt", "passwordChangeRequired", "passwordExpired");
    }

    private void assertSchemas(Map<String, Object> openApi) {
        Map<String, Object> schemas = asMap(asMap(openApi.get("components")).get("schemas"));
        Map<String, Object> captcha = asMap(schemas.get("CaptchaResponse"));
        Map<String, Object> loginRequest = asMap(schemas.get("LoginRequest"));
        Map<String, Object> loginResponse = asMap(schemas.get("LoginResponse"));
        Map<String, Object> loginUser = asMap(schemas.get("LoginUser"));

        assertThat(asList(captcha.get("required"))).containsExactlyInAnyOrder("captchaId", "imageBase64", "expireSeconds");
        assertThat(asMap(captcha.get("properties"))).containsKeys("captchaId", "imageBase64", "expireSeconds");
        assertThat(asList(loginRequest.get("required"))).containsExactlyInAnyOrder("loginAccount", "password");
        assertThat(asMap(loginRequest.get("properties")))
                .containsKeys("loginAccount", "password", "captchaId", "captchaCode");
        assertThat(asList(loginResponse.get("required")))
                .containsExactlyInAnyOrder("token", "expiresAt", "passwordChangeRequired", "passwordExpired", "user");
        assertThat(asList(loginUser.get("required")))
                .containsExactlyInAnyOrder("userId", "loginAccount", "realName", "deptId");
        assertThat(asMap(loginUser.get("properties")))
                .containsKeys("userId", "loginAccount", "realName", "deptId");
    }

    private Path locateRepoRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.exists(current.resolve(OPENAPI_REL))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("未找到仓库根目录");
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asMap(Object value) {
        assertThat(value).isInstanceOf(Map.class);
        return (Map<String, Object>) value;
    }

    @SuppressWarnings("unchecked")
    private List<Object> asList(Object value) {
        assertThat(value).isInstanceOf(List.class);
        return (List<Object>) value;
    }

    private List<Integer> asIntList(Object value) {
        return asList(value).stream().map(item -> ((Number) item).intValue()).toList();
    }
}
