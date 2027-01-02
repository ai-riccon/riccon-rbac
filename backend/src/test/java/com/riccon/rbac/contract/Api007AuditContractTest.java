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

import com.riccon.rbac.audit.AbstractAuditIntegrationTest;
import com.riccon.rbac.platform.AbstractIntegrationTest.HttpResult;

/**
 * API-RBAC-007 审计接口文档与 OpenAPI 3.1 契约一致性及运行时参数/权限边界测试（TC-AUDIT-01-037）。
 */
class Api007AuditContractTest extends AbstractAuditIntegrationTest {

    private static final String DOC_REL = "docs/design/rbac/rbac-api-007-audit-revised.md";
    private static final String OPENAPI_REL = "docs/design/rbac/rbac-api-007-audit-revised.openapi.yaml";

    @Test
    @Tag("AC-AUDIT-01-01")
    void openapiMatchesApiDoc() throws IOException {
        Path repoRoot = locateRepoRoot();
        String doc = Files.readString(repoRoot.resolve(DOC_REL), StandardCharsets.UTF_8);
        String yamlText = Files.readString(repoRoot.resolve(OPENAPI_REL), StandardCharsets.UTF_8);
        Map<String, Object> openApi = new Yaml().load(yamlText);

        assertThat(openApi.get("openapi")).isEqualTo("3.1.0");
        Map<String, Object> info = asMap(openApi.get("info"));
        assertThat(info.get("version")).isEqualTo("1.1.0");
        assertThat(info.get("x-api-doc")).isEqualTo(DOC_REL);
        assertThat(asList(info.get("x-envelope-fields"))).containsExactly("code", "message", "data", "traceId");
        for (int i = 1; i <= 5; i++) {
            assertThat(doc).contains(String.format("API-RBAC-007-%02d", i));
        }
        assertThat(doc).contains("IF-AUDIT-01", "IF-AUDIT-02", "IF-AUDIT-05", "IF-AUDIT-06", "IF-AUDIT-07",
                "sys:audit:query", "sys:audit:export", "sys:sensitive-data:view",
                "170001", "170002", "170003", "170004", "100008");

        Map<String, Object> paths = asMap(openApi.get("paths"));
        assertThat(paths).containsOnlyKeys(
                "/v1/audit/operation-logs", "/v1/audit/login-logs",
                "/v1/audit/operation-logs/export", "/v1/audit/login-logs/export",
                "/v1/audit/full-accounts");
        Map<String, Object> operationLogs = asMap(asMap(paths.get("/v1/audit/operation-logs")).get("get"));
        Map<String, Object> loginLogs = asMap(asMap(paths.get("/v1/audit/login-logs")).get("get"));
        Map<String, Object> exportOperation =
                asMap(asMap(paths.get("/v1/audit/operation-logs/export")).get("post"));
        Map<String, Object> exportLogin = asMap(asMap(paths.get("/v1/audit/login-logs/export")).get("post"));
        Map<String, Object> fullAccounts = asMap(asMap(paths.get("/v1/audit/full-accounts")).get("post"));
        assertOperation(operationLogs, "listOperationLogs", "sys:audit:query", false);
        assertOperation(loginLogs, "listLoginLogs", "sys:audit:query", false);
        assertOperation(exportOperation, "exportOperationLogs", "sys:audit:export", true);
        assertOperation(exportLogin, "exportLoginLogs", "sys:audit:export", true);
        assertOperation(fullAccounts, "viewFullAuditAccounts", "sys:sensitive-data:view", true);
        assertThat(exportOperation.get("x-idempotent")).isEqualTo(false);
        assertThat(exportLogin.get("x-idempotent")).isEqualTo(false);
        assertThat(fullAccounts.get("x-idempotent")).isEqualTo(false);

        Map<String, Object> schemas = asMap(asMap(openApi.get("components")).get("schemas"));
        assertThat(asList(asMap(schemas.get("OperationLogItem")).get("required"))).contains(
                "logId", "operateTime", "operatorId", "operatorAccount", "sourceIp", "moduleType",
                "operationType", "targetType", "targetId", "targetName", "resultStatus",
                "changeBefore", "changeAfter", "extraInfo", "failureReason");
        assertThat(asList(asMap(schemas.get("OperationLogPage")).get("required")))
                .containsExactlyInAnyOrder("total", "totalCapped", "list", "nextCursor");
        assertThat(asList(asMap(schemas.get("LoginLogItem")).get("required"))).contains(
                "logId", "operateTime", "loginAccount", "eventType", "sourceIp", "resultStatus",
                "failureReason", "operatorId", "operatorAccount");
        assertThat(asList(asMap(schemas.get("LoginLogPage")).get("required")))
                .containsExactlyInAnyOrder("total", "totalCapped", "list", "nextCursor");
        assertThat(asList(asMap(schemas.get("FullAccountRequest")).get("required")))
                .containsExactlyInAnyOrder("logType", "logId", "operateTime");
        assertThat(asList(asMap(schemas.get("FullAccountResult")).get("required"))).contains(
                "logType", "logId", "operateTime", "operatorAccount", "loginAccount");

        assertRuntimeGuards();
    }

    private void assertOperation(
            Map<String, Object> operation, String operationId, String permission, boolean exemptIdempotency) {
        assertThat(operation.get("operationId")).isEqualTo(operationId);
        assertThat(operation.get("x-required-permission")).isEqualTo(permission);
        if (exemptIdempotency) {
            assertThat(operation.get("x-idempotent")).isEqualTo(false);
        } else {
            assertThat(operation.get("x-idempotent")).isNotEqualTo(true);
            assertThat(operation.get("x-idempotent")).isNotEqualTo(false);
        }
    }

    private void assertRuntimeGuards() {
        assertError(getOperationLogs(null, null), 401, 100002, "未认证或凭证已过期");
        assertError(getLoginLogs(null, null), 401, 100002, "未认证或凭证已过期");
        assertError(viewFullAccounts(null, fullAccountBody("LOGIN_LOG", "1", "2026-12-02T09:00:00+08:00")),
                401, 100002, "未认证或凭证已过期");

        seedEnabledUser("contract_noperm", "契约无权", PWD_VALID_8);
        String plain = loginToken("contract_noperm", PWD_VALID_8);
        assertError(getOperationLogs(plain, null), 403, 100003, "无操作权限");
        assertError(getLoginLogs(plain, null), 403, 100003, "无操作权限");
        assertError(viewFullAccounts(plain, fullAccountBody("LOGIN_LOG", "1", "2026-12-02T09:00:00+08:00")),
                403, 100003, "无操作权限");

        String admin = loginAuditAdmin("contract_admin", PERM_AUDIT_QUERY);
        assertError(getOperationLogs(admin, "pageNum=0"), 400, 100001, "请求参数不合法");
        assertError(getOperationLogs(admin, "pageSize=201"), 400, 100001, "请求参数不合法");
        assertError(getOperationLogs(admin, "moduleType=OTHER"), 400, 100001, "请求参数不合法");
        assertError(getOperationLogs(admin, "startTime=2026-12-02T10:00:00%2B08:00"
                + "&endTime=2026-12-02T10:00:00%2B08:00"), 400, 170001, "时间范围不合法");
        assertError(getOperationLogs(admin, "pageNum=52&pageSize=200"), 400, 170002, "分页参数不合法");
        assertError(getLoginLogs(admin, "eventType=OTHER"), 400, 100001, "请求参数不合法");

        String sensitive = loginSensitiveAdmin("contract_sensitive", PERM_AUDIT_QUERY);
        assertError(viewFullAccounts(sensitive, null), 400, 100001, "请求参数不合法");
        assertError(viewFullAccounts(sensitive,
                fullAccountBody("OTHER", "1", "2026-12-02T09:00:00+08:00")), 400, 100001, "请求参数不合法");
        assertError(viewFullAccounts(sensitive,
                fullAccountBody("LOGIN_LOG", "999999", "2026-12-02T09:00:00+08:00")),
                404, 100004, "资源不存在");
    }

    private Path locateRepoRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.exists(current.resolve(DOC_REL))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("无法定位仓库根目录");
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asMap(Object value) {
        return (Map<String, Object>) value;
    }

    @SuppressWarnings("unchecked")
    private List<Object> asList(Object value) {
        return (List<Object>) value;
    }
}
