package com.riccon.rbac.contract;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

import com.riccon.rbac.role.AbstractRoleIntegrationTest;

/**
 * API-RBAC-003 角色管理接口文档、OpenAPI 3.1 契约一致性与运行时鉴权/参数约束测试（TC-ROLE-01-021）。
 */
class Api003RoleContractTest extends AbstractRoleIntegrationTest {

    private static final String DOC_REL = "docs/design/rbac/rbac-api-003-role-revised.md";
    private static final String OPENAPI_REL = "docs/design/rbac/rbac-api-003-role-revised.openapi.yaml";

    @Test
    @Tag("AC-ROLE-01-01")
    void openapiMatchesApiDoc() throws IOException {
        Path repoRoot = locateRepoRoot();
        String docText = Files.readString(repoRoot.resolve(DOC_REL), StandardCharsets.UTF_8);
        String openApiText = Files.readString(repoRoot.resolve(OPENAPI_REL), StandardCharsets.UTF_8);
        Map<String, Object> openApi = new Yaml().load(openApiText);

        assertEnvelopeAndDocument(openApi, docText);
        assertOperationsAndPermissions(openApi, docText);
        assertSchemas(openApi);
        assertRuntimeAuthAndParameterConstraints();
    }

    private void assertEnvelopeAndDocument(Map<String, Object> openApi, String docText) {
        Map<String, Object> info = asMap(openApi.get("info"));
        assertThat(openApi.get("openapi")).isEqualTo("3.1.0");
        assertThat(info.get("version")).isEqualTo("1.1.0");
        assertThat(info.get("x-api-doc")).isEqualTo(DOC_REL);
        assertThat(asList(info.get("x-envelope-fields")))
                .containsExactly("code", "message", "data", "traceId");
        assertThat(asList(info.get("x-forbidden-aliases")))
                .contains("trace_id", "requestId", "x-request-id");
        for (int index = 1; index <= 13; index++) {
            assertThat(docText).contains(String.format("API-RBAC-003-%02d", index));
        }
        assertThat(docText).contains(
                "/v1/roles", "/v1/roles/{roleId}", "/v1/roles/{roleId}/menus",
                "/v1/roles/{roleId}/data-scope", "/v1/roles/{roleId}/status",
                "/v1/authz/permissions", "/v1/authz/data-scope", "/v1/authz/data-scope/check",
                "/v1/authz/permission-check", "/v1/authz/menus",
                "listRoles", "getRoleDetail", "createRole", "updateRole", "assignRoleMenus",
                "updateRoleDataScope", "updateRoleStatus", "deleteRole",
                "getCurrentPermissions", "getCurrentDataScope", "checkDataScope",
                "checkPermission", "getCurrentMenus",
                "IF-ROLE-01", "IF-ROLE-02", "IF-ROLE-03", "IF-ROLE-04", "IF-ROLE-05",
                "IF-ROLE-06", "IF-ROLE-07", "IF-ROLE-08", "IF-ROLE-09", "IF-ROLE-10",
                "IF-ROLE-11", "IF-ROLE-12", "IF-ROLE-13", "IF-ROLE-14", "IF-ROLE-15",
                "IF-ROLE-16", "IF-ROLE-17",
                "sys:role:list", "sys:role:create", "sys:role:update",
                "sys:role:assign-permissions", "sys:role:data-scope", "sys:role:status",
                "sys:role:delete", "Idempotency-Key", "Idempotent-Replay",
                "130001", "130002", "130003", "130004", "130005", "130006", "130007",
                "130008", "130009", "130010", "130011", "130012", "130013", "130014");
    }

    private void assertOperationsAndPermissions(Map<String, Object> openApi, String docText) {
        Map<String, Object> paths = asMap(openApi.get("paths"));
        assertThat(paths).containsOnlyKeys(
                "/v1/roles", "/v1/roles/{roleId}", "/v1/roles/{roleId}/menus",
                "/v1/roles/{roleId}/data-scope", "/v1/roles/{roleId}/status",
                "/v1/authz/permissions", "/v1/authz/data-scope", "/v1/authz/data-scope/check",
                "/v1/authz/permission-check", "/v1/authz/menus");
        Map<String, Object> roles = asMap(paths.get("/v1/roles"));
        assertThat(roles).containsOnlyKeys("get", "post");
        Map<String, Object> roleItem = asMap(paths.get("/v1/roles/{roleId}"));
        assertThat(roleItem).containsOnlyKeys("get", "put", "delete");
        assertGet(asMap(roles.get("get")), "listRoles", "sys:role:list");
        assertWrite(asMap(roles.get("post")), "createRole", "sys:role:create", new int[] {
            100001, 100002, 100003, 100005, 100006, 100007, 100500, 110006, 110007,
            130001, 130002, 130009, 130010, 130011, 130012, 130013, 130014
        }, List.of("roleName", "roleCode", "enableStatus", "dataScopeType", "customDeptIds",
                "remark", "menuIds"), List.of("roleId", "version"));
        assertGet(asMap(roleItem.get("get")), "getRoleDetail", "sys:role:list");
        assertWrite(asMap(roleItem.get("put")), "updateRole", "sys:role:update", new int[] {
            100001, 100002, 100003, 100004, 100005, 100006, 100007, 100500, 110006, 110007,
            130001, 130003, 130004, 130013
        }, List.of("roleId(path)", "roleName", "roleCode", "remark", "version"),
                List.of("roleId", "version"));
        assertWrite(asMap(roleItem.get("delete")), "deleteRole", "sys:role:delete", new int[] {
            100001, 100002, 100003, 100004, 100005, 100006, 100007, 100500, 110006, 110007,
            130006, 130008
        }, List.of("roleId(path)", "version"), List.of());
        assertWrite(asMap(asMap(paths.get("/v1/roles/{roleId}/menus")).get("put")),
                "assignRoleMenus", "sys:role:assign-permissions", new int[] {
                    100001, 100002, 100003, 100004, 100005, 100006, 100007, 100500, 110006,
                    110007, 130007, 130009
                }, List.of("roleId(path)", "menuIds", "version"), List.of("roleId", "version"));
        assertWrite(asMap(asMap(paths.get("/v1/roles/{roleId}/data-scope")).get("put")),
                "updateRoleDataScope", "sys:role:data-scope", new int[] {
                    100001, 100002, 100003, 100004, 100005, 100006, 100007, 100500, 110006,
                    110007, 130004, 130010, 130011, 130012
                }, List.of("roleId(path)", "dataScopeType", "customDeptIds", "version"),
                List.of("roleId", "dataScopeType", "customDeptIds", "version"));
        assertWrite(asMap(asMap(paths.get("/v1/roles/{roleId}/status")).get("put")),
                "updateRoleStatus", "sys:role:status", new int[] {
                    100001, 100002, 100003, 100004, 100005, 100006, 100007, 100500, 110006,
                    110007, 130005
                }, List.of("roleId(path)", "enableStatus", "version"),
                List.of("roleId", "enableStatus", "version"));
        assertGet(asMap(asMap(paths.get("/v1/authz/permissions")).get("get")),
                "getCurrentPermissions", "AUTHENTICATED");
        assertGet(asMap(asMap(paths.get("/v1/authz/data-scope")).get("get")),
                "getCurrentDataScope", "AUTHENTICATED");
        assertGet(asMap(asMap(paths.get("/v1/authz/data-scope/check")).get("get")),
                "checkDataScope", "AUTHENTICATED");
        assertGet(asMap(asMap(paths.get("/v1/authz/permission-check")).get("get")),
                "checkPermission", "AUTHENTICATED");
        assertGet(asMap(asMap(paths.get("/v1/authz/menus")).get("get")),
                "getCurrentMenus", "AUTHENTICATED");
        Map<String, Object> deleteOp = asMap(roleItem.get("delete"));
        Map<String, Object> versionParam = findParameter(deleteOp, "version");
        assertThat(versionParam.get("in")).isEqualTo("query");
        assertThat(versionParam.get("required")).isEqualTo(true);
        assertThat(docText).contains("DELETE /v1/roles/{roleId}");
    }

    private void assertGet(Map<String, Object> operation, String operationId, String permission) {
        assertThat(operation.get("operationId")).isEqualTo(operationId);
        assertThat(operation.get("x-required-permission")).isEqualTo(permission);
        assertThat(operation.get("x-idempotent")).isNotEqualTo(true);
    }

    private void assertWrite(
            Map<String, Object> operation, String operationId, String permission, int[] errorCodes,
            List<String> fingerprint, List<String> snapshot) {
        assertThat(operation.get("operationId")).isEqualTo(operationId);
        assertThat(operation.get("x-required-permission")).isEqualTo(permission);
        assertThat(operation.get("x-idempotent")).isEqualTo(true);
        assertThat(asIntList(operation.get("x-error-codes")))
                .containsExactlyInAnyOrderElementsOf(
                        java.util.Arrays.stream(errorCodes).boxed().toList());
        assertThat(asList(operation.get("x-idempotency-fingerprint"))).containsExactlyElementsOf(fingerprint);
        assertThat(asList(operation.get("x-idempotency-response-snapshot"))).containsExactlyElementsOf(snapshot);
        Map<String, Object> keyParam = findParameter(operation, "Idempotency-Key");
        assertThat(keyParam.get("in")).isEqualTo("header");
        assertThat(keyParam.get("required")).isEqualTo(true);
        Map<String, Object> keySchema = asMap(keyParam.get("schema"));
        assertThat(keySchema.get("minLength")).isEqualTo(8);
        assertThat(keySchema.get("maxLength")).isEqualTo(64);
        Map<String, Object> okResponse = asMap(asMap(operation.get("responses")).get("200"));
        assertThat(asMap(okResponse.get("headers"))).containsKey("Idempotent-Replay");
    }

    private void assertSchemas(Map<String, Object> openApi) {
        Map<String, Object> schemas = asMap(asMap(openApi.get("components")).get("schemas"));
        Map<String, Object> item = asMap(schemas.get("RoleItem"));
        assertThat(asList(item.get("required"))).containsExactlyInAnyOrder(
                "roleId", "roleName", "roleCode", "enableStatus", "dataScopeType",
                "customDeptIds", "remark", "isBuiltin", "userCount", "version");
        Map<String, Object> detail = asMap(schemas.get("RoleDetail"));
        assertThat(asList(detail.get("required"))).contains(
                "roleId", "roleName", "roleCode", "enableStatus", "dataScopeType",
                "customDeptIds", "remark", "isBuiltin", "userCount", "version", "permissionItems");
        Map<String, Object> permissionItem = asMap(schemas.get("PermissionItem"));
        assertThat(asList(permissionItem.get("required")))
                .containsExactlyInAnyOrder("menuId", "parentId", "menuName", "menuType", "permissionCode");
        Map<String, Object> create = asMap(schemas.get("CreateRoleRequest"));
        assertThat(asList(create.get("required"))).containsExactlyInAnyOrder("roleName", "roleCode");
        assertThat(create.get("additionalProperties")).isEqualTo(false);
        Map<String, Object> createProps = asMap(create.get("properties"));
        assertThat(asMap(createProps.get("roleName")).get("maxLength")).isEqualTo(64);
        assertThat(asMap(createProps.get("roleCode")).get("maxLength")).isEqualTo(64);
        assertThat(asMap(createProps.get("remark")).get("maxLength")).isEqualTo(500);
        assertThat(asMap(createProps.get("menuIds")).get("maxItems")).isEqualTo(5000);
        assertThat(asMap(createProps.get("customDeptIds")).get("maxItems")).isEqualTo(2000);
        for (String name : List.of("UpdateRoleRequest", "AssignRoleMenusRequest",
                "UpdateRoleDataScopeRequest", "UpdateRoleStatusRequest")) {
            Map<String, Object> schema = asMap(schemas.get(name));
            assertThat(asList(schema.get("required"))).contains("version");
            assertThat(schema.get("additionalProperties")).isEqualTo(false);
        }
        assertThat(asList(asMap(schemas.get("RolePage")).get("required")))
                .containsExactlyInAnyOrder("total", "list");
    }

    private void assertRuntimeAuthAndParameterConstraints() {
        String validKey = "CONTRACT-ROLE-KEY-01";
        Map<String, Object> createBody = createValidBody();
        Map<String, Object> updateBody = updateValidBody();
        Map<String, Object> assignBody = body("menuIds", List.of(), "version", 0);
        Map<String, Object> scopeBody = body("dataScopeType", "SELF", "customDeptIds", List.of(), "version", 0);
        Map<String, Object> statusBody = body("enableStatus", "DISABLED", "version", 0);
        if (validKey.length() < 8) {
            throw new IllegalStateException("invalid contract key");
        }
        assertUnauthenticated(createBody, updateBody, assignBody, scopeBody, statusBody, validKey);
        String noPermission = loginWithoutPermissions("role_contract_noperm");
        assertForbidden(noPermission, createBody, updateBody, assignBody, scopeBody, statusBody, validKey);
        String admin = loginAsBuiltin("role_contract_admin");
        assertListConstraints(admin);
        assertCreateConstraints(admin, validKey);
        assertUpdateConstraints(admin, validKey);
        assertAssignConstraints(admin, validKey);
        assertDataScopeConstraints(admin, validKey);
        assertStatusConstraints(admin, validKey);
        assertDeleteConstraints(admin, validKey);
    }

    private void assertUnauthenticated(
            Map<String, Object> createBody, Map<String, Object> updateBody,
            Map<String, Object> assignBody, Map<String, Object> scopeBody,
            Map<String, Object> statusBody, String key) {
        assertError(requestJson("GET", "/v1/roles", null, null, null), 401, 100002);
        assertError(requestJson("GET", "/v1/roles/1", null, null, null), 401, 100002);
        assertError(requestJson("POST", "/v1/roles", createBody, null, idempotencyHeaders(key)), 401, 100002);
        assertError(requestJson("PUT", "/v1/roles/1", updateBody, null, idempotencyHeaders(key)), 401, 100002);
        assertError(requestJson("PUT", "/v1/roles/1/menus", assignBody, null, idempotencyHeaders(key)),
                401, 100002);
        assertError(requestJson("PUT", "/v1/roles/1/data-scope", scopeBody, null, idempotencyHeaders(key)),
                401, 100002);
        assertError(requestJson("PUT", "/v1/roles/1/status", statusBody, null, idempotencyHeaders(key)),
                401, 100002);
        assertError(requestJson("DELETE", "/v1/roles/1?version=0", null, null, idempotencyHeaders(key)),
                401, 100002);
    }

    private void assertForbidden(
            String token, Map<String, Object> createBody, Map<String, Object> updateBody,
            Map<String, Object> assignBody, Map<String, Object> scopeBody,
            Map<String, Object> statusBody, String key) {
        assertError(getRoles(token, null), 403, 100003);
        assertError(getRoleDetail(token, "1"), 403, 100003);
        assertError(requestJson("POST", "/v1/roles", createBody, token, idempotencyHeaders(key)),
                403, 100003);
        assertError(requestJson("PUT", "/v1/roles/1", updateBody, token, idempotencyHeaders(key)),
                403, 100003);
        assertError(requestJson("PUT", "/v1/roles/1/menus", assignBody, token, idempotencyHeaders(key)),
                403, 100003);
        assertError(requestJson("PUT", "/v1/roles/1/data-scope", scopeBody, token, idempotencyHeaders(key)),
                403, 100003);
        assertError(requestJson("PUT", "/v1/roles/1/status", statusBody, token, idempotencyHeaders(key)),
                403, 100003);
        assertError(requestJson("DELETE", "/v1/roles/1?version=0", null, token, idempotencyHeaders(key)),
                403, 100003);
    }

    private void assertListConstraints(String token) {
        assertError(getRoles(token, "pageNum=0"), 400, 100001);
        assertError(getRoles(token, "pageSize=201"), 400, 100001);
        assertError(getRoles(token, "pageNum=502&pageSize=20"), 400, 100001);
        assertError(getRoles(token, "enableStatus=OTHER"), 400, 100001);
        assertError(getRoles(token, "roleName=" + "名".repeat(65)), 400, 100001);
        assertError(getRoles(token, "roleCode=" + "C".repeat(65)), 400, 100001);
        assertError(getRoleDetail(token, "abc"), 400, 100001);
        assertError(getRoleDetail(token, "0"), 400, 100001);
        assertError(getRoleDetail(token, "999999"), 404, 100004);
    }

    private void assertCreateConstraints(String token, String key) {
        assertError(requestJson("POST", "/v1/roles", createValidBody(), token, idempotencyHeaders("SHORT")),
                400, 100001);
        assertError(requestJson("POST", "/v1/roles", createValidBody(), token, null), 400, 100001);
        assertError(requestJson("POST", "/v1/roles", body("roleName", "", "roleCode", "C1"),
                token, idempotencyHeaders(key + "-A")), 400, 130013);
        assertError(requestJson("POST", "/v1/roles", body("roleName", "角色", "roleCode", ""),
                token, idempotencyHeaders(key + "-B")), 400, 130014);
        assertError(requestJson("POST", "/v1/roles",
                body("roleName", "角色", "roleCode", "C2", "enableStatus", "OTHER"),
                token, idempotencyHeaders(key + "-C")), 400, 100001);
        assertError(requestJson("POST", "/v1/roles",
                body("roleName", "角色", "roleCode", "C3", "dataScopeType", "GLOBAL"),
                token, idempotencyHeaders(key + "-D")), 400, 130012);
        assertError(requestJson("POST", "/v1/roles",
                body("roleName", "角色", "roleCode", "C4", "menuIds", List.of("abc")),
                token, idempotencyHeaders(key + "-E")), 400, 100001);
        assertError(requestJson("POST", "/v1/roles",
                body("roleName", "名".repeat(65), "roleCode", "C5"),
                token, idempotencyHeaders(key + "-F")), 400, 100001);
    }

    private void assertUpdateConstraints(String token, String key) {
        assertError(requestJson("PUT", "/v1/roles/abc", updateValidBody(), token, idempotencyHeaders(key)),
                400, 100001);
        assertError(requestJson("PUT", "/v1/roles/0", updateValidBody(), token, idempotencyHeaders(key)),
                400, 100001);
        assertError(requestJson("PUT", "/v1/roles/1",
                body("roleName", "更新", "remark", "", "version", null),
                token, idempotencyHeaders(key)), 400, 100001);
        assertError(requestJson("PUT", "/v1/roles/1",
                body("roleName", "更新", "remark", "", "version", -1),
                token, idempotencyHeaders(key)), 400, 100001);
        assertError(requestJson("PUT", "/v1/roles/1",
                body("roleName", "", "remark", "", "version", 0),
                token, idempotencyHeaders(key)), 400, 130013);
        assertError(requestJson("PUT", "/v1/roles/1",
                body("roleName", "名".repeat(65), "remark", "", "version", 0),
                token, idempotencyHeaders(key)), 400, 100001);
        assertError(requestJson("PUT", "/v1/roles/999999", updateValidBody(),
                token, idempotencyHeaders(key + "-NF")), 404, 100004);
    }

    private void assertAssignConstraints(String token, String key) {
        assertError(requestJson("PUT", "/v1/roles/abc/menus", body("menuIds", List.of(), "version", 0),
                token, idempotencyHeaders(key)), 400, 100001);
        assertError(requestJson("PUT", "/v1/roles/1/menus", body("version", 0),
                token, idempotencyHeaders(key)), 400, 100001);
        assertError(requestJson("PUT", "/v1/roles/1/menus", body("menuIds", List.of()),
                token, idempotencyHeaders(key)), 400, 100001);
        assertError(requestJson("PUT", "/v1/roles/1/menus", body("menuIds", List.of("abc"), "version", 0),
                token, idempotencyHeaders(key)), 400, 100001);
        assertError(requestJson("PUT", "/v1/roles/999999/menus", body("menuIds", List.of(), "version", 0),
                token, idempotencyHeaders(key + "-NF")), 404, 100004);
    }

    private void assertDataScopeConstraints(String token, String key) {
        assertError(requestJson("PUT", "/v1/roles/1/data-scope", body("customDeptIds", List.of(), "version", 0),
                token, idempotencyHeaders(key)), 400, 100001);
        assertError(requestJson("PUT", "/v1/roles/1/data-scope",
                body("dataScopeType", "GLOBAL", "version", 0),
                token, idempotencyHeaders(key)), 400, 130012);
        assertError(requestJson("PUT", "/v1/roles/1/data-scope",
                body("dataScopeType", "SELF", "customDeptIds", List.of(), "version", null),
                token, idempotencyHeaders(key)), 400, 100001);
        assertError(requestJson("PUT", "/v1/roles/999999/data-scope",
                body("dataScopeType", "SELF", "customDeptIds", List.of(), "version", 0),
                token, idempotencyHeaders(key + "-NF")), 404, 100004);
    }

    private void assertStatusConstraints(String token, String key) {
        assertError(requestJson("PUT", "/v1/roles/1/status", body("enableStatus", "OTHER", "version", 0),
                token, idempotencyHeaders(key)), 400, 100001);
        assertError(requestJson("PUT", "/v1/roles/1/status", body("enableStatus", "DISABLED"),
                token, idempotencyHeaders(key)), 400, 100001);
        assertError(requestJson("PUT", "/v1/roles/1/status",
                body("enableStatus", "DISABLED", "version", -1),
                token, idempotencyHeaders(key)), 400, 100001);
        assertError(requestJson("PUT", "/v1/roles/999999/status",
                body("enableStatus", "DISABLED", "version", 0),
                token, idempotencyHeaders(key + "-NF")), 404, 100004);
    }

    private void assertDeleteConstraints(String token, String key) {
        assertError(requestJson("DELETE", "/v1/roles/abc?version=0", null, token, idempotencyHeaders(key)),
                400, 100001);
        assertError(requestJson("DELETE", "/v1/roles/1", null, token, idempotencyHeaders(key)), 400, 100001);
        assertError(requestJson("DELETE", "/v1/roles/1?version=-1", null, token, idempotencyHeaders(key)),
                400, 100001);
        assertError(requestJson("DELETE", "/v1/roles/1?version=abc", null, token, idempotencyHeaders(key)),
                400, 100001);
        assertError(requestJson("DELETE", "/v1/roles/1?version=0", null, token, idempotencyHeaders("SHORT")),
                400, 100001);
        assertError(requestJson("DELETE", "/v1/roles/1?version=0", null, token, null), 400, 100001);
        assertError(requestJson("DELETE", "/v1/roles/999999?version=0", null, token,
                idempotencyHeaders(key + "-NF")), 404, 100004);
    }

    private Map<String, Object> createValidBody() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("roleName", "契约角色");
        body.put("roleCode", "CONTRACT_ROLE");
        return body;
    }

    private Map<String, Object> updateValidBody() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("roleName", "契约更新角色");
        body.put("roleCode", "CONTRACT_ROLE");
        body.put("remark", "");
        body.put("version", 0);
        return body;
    }

    private void assertError(HttpResult result, int status, int code) {
        assertThat(result.status()).as("HTTP 状态 body=%s", result.rawBody()).isEqualTo(status);
        assertThat(result.body().path("code").asInt()).as("业务码 body=%s", result.rawBody()).isEqualTo(code);
        assertThat(result.body().path("data").isNull()).as("data 应为 null body=%s", result.rawBody()).isTrue();
    }

    private Map<String, Object> findParameter(Map<String, Object> operation, String name) {
        for (Object item : asList(operation.get("parameters"))) {
            Map<String, Object> parameter = asMap(item);
            if (name.equals(parameter.get("name"))) {
                return parameter;
            }
        }
        throw new AssertionError("未找到参数: " + name);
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
