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

import com.riccon.rbac.menu.AbstractMenuIntegrationTest;

/**
 * API-RBAC-004 菜单管理接口文档、OpenAPI 3.1 契约一致性与运行时参数/鉴权约束测试（TC-MENU-01-023）。
 */
class Api004MenuContractTest extends AbstractMenuIntegrationTest {

    private static final String DOC_REL = "docs/design/rbac/rbac-api-004-menu-revised.md";
    private static final String OPENAPI_REL = "docs/design/rbac/rbac-api-004-menu-revised.openapi.yaml";

    @Test
    @Tag("AC-MENU-01-01")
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
        assertThat(docText).contains(
                "API-RBAC-004-01", "API-RBAC-004-02", "API-RBAC-004-03", "API-RBAC-004-04", "API-RBAC-004-05",
                "/v1/menus", "/v1/menus/{menuId}", "/v1/menus/{menuId}/status",
                "getMenuTree", "createMenu", "updateMenu", "updateMenuStatus", "deleteMenu",
                "IF-MENU-01", "IF-MENU-02", "IF-MENU-03", "IF-MENU-04", "IF-MENU-05", "IF-MENU-06",
                "sys:menu:list", "sys:menu:create", "sys:menu:update", "sys:menu:status", "sys:menu:delete",
                "140001", "140002", "140003", "140004", "140005", "140006", "140007",
                "140008", "140009", "140010", "140011", "140012", "Idempotency-Key", "Idempotent-Replay");
    }

    private void assertOperationsAndPermissions(Map<String, Object> openApi, String docText) {
        Map<String, Object> paths = asMap(openApi.get("paths"));
        assertThat(paths).containsOnlyKeys("/v1/menus", "/v1/menus/{menuId}", "/v1/menus/{menuId}/status");
        Map<String, Object> menusPath = asMap(paths.get("/v1/menus"));
        assertThat(menusPath).containsOnlyKeys("get", "post");
        Map<String, Object> menuIdPath = asMap(paths.get("/v1/menus/{menuId}"));
        assertThat(menuIdPath).containsOnlyKeys("put", "delete");
        Map<String, Object> statusPath = asMap(paths.get("/v1/menus/{menuId}/status"));
        assertThat(statusPath).containsOnlyKeys("put");

        Map<String, Object> getOp = asMap(menusPath.get("get"));
        assertThat(getOp.get("operationId")).isEqualTo("getMenuTree");
        assertThat(getOp.get("x-required-permission")).isEqualTo("sys:menu:list");
        assertThat(getOp.get("x-idempotent")).isNotEqualTo(true);
        assertThat(asIntList(getOp.get("x-error-codes")))
                .containsExactlyInAnyOrder(100002, 100003, 100007, 100500, 110006, 110007);
        assertThat(docText).contains("GET /v1/menus", "MenuTreeResult", "MenuTreeNode");

        Map<String, Object> postOp = asMap(menusPath.get("post"));
        assertOperation(postOp, "createMenu", "sys:menu:create", new int[] {
            100001, 100002, 100003, 100005, 100006, 100007, 100500, 110006, 110007,
            140001, 140002, 140003, 140004, 140005, 140006, 140007, 140011, 140012
        });
        assertThat(asList(postOp.get("x-idempotency-fingerprint")))
                .containsExactly("parentId", "menuName", "menuType", "permissionCode", "displayOrder", "enableStatus");
        assertThat(asList(postOp.get("x-idempotency-response-snapshot")))
                .containsExactly("menuId", "version");
        assertIdempotencyContract(postOp);
        assertThat(schemaRef(postOp)).endsWith("/CreateMenuRequest");
        assertThat(docText).contains("POST /v1/menus", "CreateMenuRequest", "MenuIdVersion");

        Map<String, Object> putOp = asMap(menuIdPath.get("put"));
        assertOperation(putOp, "updateMenu", "sys:menu:update", new int[] {
            100001, 100002, 100003, 100004, 100005, 100006, 100007, 100500, 110006, 110007,
            140001, 140002, 140003, 140004, 140005, 140006, 140007, 140008, 140009, 140011, 140012
        });
        assertThat(asList(putOp.get("x-idempotency-fingerprint")))
                .containsExactly("menuId(path)", "parentId", "menuName", "menuType", "permissionCode",
                        "displayOrder", "enableStatus", "version");
        assertThat(asList(putOp.get("x-idempotency-response-snapshot"))).containsExactly("menuId", "version");
        assertIdempotencyContract(putOp);
        assertThat(schemaRef(putOp)).endsWith("/UpdateMenuRequest");
        assertPathParameter(putOp, "menuId");
        assertThat(docText).contains("PUT /v1/menus/{menuId}", "UpdateMenuRequest");

        Map<String, Object> deleteOp = asMap(menuIdPath.get("delete"));
        assertOperation(deleteOp, "deleteMenu", "sys:menu:delete", new int[] {
            100001, 100002, 100003, 100004, 100005, 100006, 100007, 100500,
            110006, 110007, 140010
        });
        assertThat(asList(deleteOp.get("x-idempotency-fingerprint"))).containsExactly("menuId(path)", "version");
        assertThat(asList(deleteOp.get("x-idempotency-response-snapshot"))).containsExactly("affectedRoleCount");
        assertIdempotencyContract(deleteOp);
        assertPathParameter(deleteOp, "menuId");
        Map<String, Object> versionParam = findParameter(deleteOp, "version");
        assertThat(versionParam.get("in")).isEqualTo("query");
        assertThat(versionParam.get("required")).isEqualTo(true);
        Map<String, Object> versionSchema = asMap(versionParam.get("schema"));
        assertThat(versionSchema.get("type")).isEqualTo("integer");
        assertThat(versionSchema.get("minimum")).isEqualTo(0);
        assertThat(docText).contains("DELETE /v1/menus/{menuId}");

        Map<String, Object> statusOp = asMap(statusPath.get("put"));
        assertOperation(statusOp, "updateMenuStatus", "sys:menu:status", new int[] {
            100001, 100002, 100003, 100004, 100005, 100006, 100007, 100500, 110006, 110007
        });
        assertThat(asList(statusOp.get("x-idempotency-fingerprint")))
                .containsExactly("menuId(path)", "enableStatus", "version");
        assertThat(asList(statusOp.get("x-idempotency-response-snapshot")))
                .containsExactly("menuId", "enableStatus", "version");
        assertIdempotencyContract(statusOp);
        assertThat(schemaRef(statusOp)).endsWith("/UpdateMenuStatusRequest");
        assertPathParameter(statusOp, "menuId");
        assertThat(docText).contains("PUT /v1/menus/{menuId}/status", "UpdateMenuStatusRequest", "MenuStatusResult");
    }

    private void assertOperation(
            Map<String, Object> operation, String operationId, String permission, int[] errorCodes) {
        assertThat(operation.get("operationId")).isEqualTo(operationId);
        assertThat(operation.get("x-required-permission")).isEqualTo(permission);
        assertThat(operation.get("x-idempotent")).isEqualTo(true);
        List<Integer> expected = java.util.Arrays.stream(errorCodes).boxed().toList();
        assertThat(asIntList(operation.get("x-error-codes"))).containsExactlyInAnyOrderElementsOf(expected);
    }

    private void assertIdempotencyContract(Map<String, Object> operation) {
        Map<String, Object> keyParam = findParameter(operation, "Idempotency-Key");
        assertThat(keyParam.get("in")).isEqualTo("header");
        assertThat(keyParam.get("required")).isEqualTo(true);
        Map<String, Object> keySchema = asMap(keyParam.get("schema"));
        assertThat(keySchema.get("type")).isEqualTo("string");
        assertThat(keySchema.get("minLength")).isEqualTo(8);
        assertThat(keySchema.get("maxLength")).isEqualTo(64);
        Map<String, Object> okResponse = asMap(asMap(operation.get("responses")).get("200"));
        assertThat(asMap(okResponse.get("headers"))).containsKey("Idempotent-Replay");
    }

    private void assertPathParameter(Map<String, Object> operation, String name) {
        Map<String, Object> param = findParameter(operation, name);
        assertThat(param.get("in")).isEqualTo("path");
        assertThat(param.get("required")).isEqualTo(true);
        Map<String, Object> schema = asMap(param.get("schema"));
        assertThat(schema.get("type")).isEqualTo("string");
        assertThat(schema.get("pattern")).isEqualTo("^[1-9][0-9]*$");
    }

    private void assertSchemas(Map<String, Object> openApi) {
        Map<String, Object> schemas = asMap(asMap(openApi.get("components")).get("schemas"));
        Map<String, Object> node = asMap(schemas.get("MenuTreeNode"));
        assertThat(asList(node.get("required"))).containsExactlyInAnyOrder(
                "menuId", "parentId", "menuName", "menuType", "permissionCode", "displayOrder",
                "enableStatus", "version", "createTime", "children");
        Map<String, Object> nodeProps = asMap(node.get("properties"));
        assertThat(nodeProps).containsKeys(
                "menuId", "parentId", "menuName", "menuType", "permissionCode", "displayOrder",
                "enableStatus", "version", "createTime", "children");
        assertThat(asMap(nodeProps.get("menuId")).get("pattern")).isEqualTo("^[1-9][0-9]*$");
        assertThat(asMap(nodeProps.get("parentId")).get("pattern")).isEqualTo("^(0|[1-9][0-9]*)$");
        assertThat(asMap(nodeProps.get("menuName")).get("maxLength")).isEqualTo(64);
        assertThat(asMap(nodeProps.get("displayOrder")).get("minimum")).isEqualTo(1);
        Map<String, Object> tree = asMap(schemas.get("MenuTreeResult"));
        assertThat(asList(tree.get("required"))).containsExactly("menus");

        Map<String, Object> create = asMap(schemas.get("CreateMenuRequest"));
        assertThat(asList(create.get("required")))
                .containsExactlyInAnyOrder("parentId", "menuName", "menuType", "displayOrder");
        assertThat(create.get("additionalProperties")).isEqualTo(false);
        Map<String, Object> createProps = asMap(create.get("properties"));
        assertThat(createProps).containsKeys(
                "parentId", "menuName", "menuType", "permissionCode", "displayOrder", "enableStatus");
        assertThat(asMap(createProps.get("parentId")).get("pattern")).isEqualTo("^(0|[1-9][0-9]*)$");
        assertThat(asMap(createProps.get("menuName")).get("minLength")).isEqualTo(1);
        assertThat(asMap(createProps.get("menuName")).get("maxLength")).isEqualTo(64);
        assertThat(asMap(createProps.get("permissionCode")).get("maxLength")).isEqualTo(100);

        Map<String, Object> update = asMap(schemas.get("UpdateMenuRequest"));
        assertThat(asList(update.get("required"))).containsExactlyInAnyOrder(
                "parentId", "menuName", "menuType", "permissionCode", "displayOrder", "enableStatus", "version");
        assertThat(update.get("additionalProperties")).isEqualTo(false);
        Map<String, Object> updateProps = asMap(update.get("properties"));
        assertThat(asMap(updateProps.get("version")).get("minimum")).isEqualTo(0);

        Map<String, Object> status = asMap(schemas.get("UpdateMenuStatusRequest"));
        assertThat(asList(status.get("required"))).containsExactlyInAnyOrder("enableStatus", "version");
        assertThat(status.get("additionalProperties")).isEqualTo(false);
        assertThat(asList(asMap(schemas.get("MenuIdVersion")).get("required")))
                .containsExactlyInAnyOrder("menuId", "version");
        assertThat(asList(asMap(schemas.get("MenuStatusResult")).get("required")))
                .containsExactlyInAnyOrder("menuId", "enableStatus", "version");
        assertThat(asList(asMap(schemas.get("DeleteMenuResult")).get("required")))
                .containsExactly("affectedRoleCount");
    }

    private void assertRuntimeAuthAndParameterConstraints() {
        String validKey = "CONTRACT-KEY-VALID-01";
        Map<String, Object> createBody = createValidBody();
        Map<String, Object> updateBody = updateValidBody();
        Map<String, Object> statusBody = statusValidBody();
        assertUnauthenticated(createBody, updateBody, statusBody, validKey);
        String noPermission = loginWithoutPermissions("menu_contract_noperm");
        assertForbidden(noPermission, createBody, updateBody, statusBody, validKey);
        String admin = loginAsBuiltin("menu_contract_admin");
        assertCreateConstraints(admin);
        assertUpdateConstraints(admin);
        assertStatusConstraints(admin);
        assertDeleteConstraints(admin);
        assertThat(activeMenuCount()).isZero();
    }

    private void assertUnauthenticated(
            Map<String, Object> createBody, Map<String, Object> updateBody,
            Map<String, Object> statusBody, String key) {
        assertError(requestJson("GET", "/v1/menus", null, null, null), 401, 100002);
        assertError(requestJson("POST", "/v1/menus", createBody, null, idempotencyHeaders(key)), 401, 100002);
        assertError(requestJson("PUT", "/v1/menus/1", updateBody, null, idempotencyHeaders(key)), 401, 100002);
        assertError(requestJson(
                "PUT", "/v1/menus/1/status", statusBody, null, idempotencyHeaders(key)), 401, 100002);
        assertError(requestJson(
                "DELETE", "/v1/menus/1?version=0", null, null, idempotencyHeaders(key)), 401, 100002);
    }

    private void assertForbidden(
            String token, Map<String, Object> createBody, Map<String, Object> updateBody,
            Map<String, Object> statusBody, String key) {
        assertError(getMenus(token), 403, 100003);
        assertError(requestJson("POST", "/v1/menus", createBody, token, idempotencyHeaders(key)), 403, 100003);
        assertError(requestJson("PUT", "/v1/menus/1", updateBody, token, idempotencyHeaders(key)), 403, 100003);
        assertError(requestJson(
                "PUT", "/v1/menus/1/status", statusBody, token, idempotencyHeaders(key)), 403, 100003);
        assertError(requestJson(
                "DELETE", "/v1/menus/1?version=0", null, token, idempotencyHeaders(key)), 403, 100003);
    }

    private void assertCreateConstraints(String token) {
        int[] seq = {0};
        assertCreateError(token, Map.of(), 100001, seq);
        assertCreateError(token, without(createValidBody(), "parentId"), 100001, seq);
        assertCreateError(token, with(createValidBody(), "parentId", "abc"), 100001, seq);
        assertCreateError(token, with(createValidBody(), "parentId", "-1"), 100001, seq);
        assertCreateError(token, without(createValidBody(), "menuName"), 100001, seq);
        assertCreateError(token, with(createValidBody(), "menuName", " "), 100001, seq);
        assertCreateError(token, with(createValidBody(), "menuName", "名".repeat(65)), 100001, seq);
        assertCreateError(token, with(createValidBody(), "menuType", "OTHER"), 100001, seq);
        assertCreateError(token, without(createValidBody(), "displayOrder"), 100001, seq);
        assertCreateError(token, with(createValidBody(), "permissionCode", "c".repeat(101)), 100001, seq);
        assertCreateError(token, with(createValidBody(), "enableStatus", "OTHER"), 100001, seq);
        assertCreateError(token, with(createValidBody(), "permissionCode", "sys:dir"), 140012, seq);
        Map<String, Object> menuBody = createValidBody();
        menuBody.put("menuType", "MENU");
        menuBody.put("permissionCode", null);
        assertCreateError(token, menuBody, 140001, seq);
        Map<String, Object> zeroOrder = createValidBody();
        zeroOrder.put("displayOrder", 0);
        assertCreateError(token, zeroOrder, 140004, seq);
        Map<String, Object> missingParent = createValidBody();
        missingParent.put("parentId", "999999");
        missingParent.put("menuType", "MENU");
        missingParent.put("permissionCode", "sys:contract:menu");
        assertCreateError(token, missingParent, 140005, seq);
        assertError(requestJson(
                "POST", "/v1/menus", createValidBody(), token, idempotencyHeaders("SHORT")), 400, 100001);
        assertError(requestJson("POST", "/v1/menus", createValidBody(), token, null), 400, 100001);
    }

    private void assertUpdateConstraints(String token) {
        int[] seq = {0};
        assertUpdateError(token, "/v1/menus/abc", updateValidBody(), 100001, seq);
        assertUpdateError(token, "/v1/menus/0", updateValidBody(), 100001, seq);
        assertUpdateError(token, "/v1/menus/1", without(updateValidBody(), "parentId"), 100001, seq);
        assertUpdateError(token, "/v1/menus/1", without(updateValidBody(), "menuName"), 100001, seq);
        assertUpdateError(token, "/v1/menus/1", with(updateValidBody(), "menuName", "名".repeat(65)), 100001, seq);
        assertUpdateError(token, "/v1/menus/1", with(updateValidBody(), "menuType", "OTHER"), 100001, seq);
        assertUpdateError(token, "/v1/menus/1", with(updateValidBody(), "menuType", null), 100001, seq);
        assertUpdateError(token, "/v1/menus/1", with(updateValidBody(), "enableStatus", "OTHER"), 100001, seq);
        assertUpdateError(token, "/v1/menus/1", without(updateValidBody(), "version"), 100001, seq);
        assertUpdateError(token, "/v1/menus/1", with(updateValidBody(), "version", -1), 100001, seq);
        assertUpdateError(token, "/v1/menus/1", with(updateValidBody(), "version", "x"), 100001, seq);
        assertUpdateError(token, "/v1/menus/1", with(updateValidBody(), "permissionCode", "c".repeat(101)), 100001, seq);
        Map<String, Object> updateBody = updateValidBody();
        assertError(requestJson("PUT", "/v1/menus/1", updateBody, token, idempotencyHeaders("SHORT")),
                400, 100001);
        assertError(requestJson("PUT", "/v1/menus/1", updateBody, token, null), 400, 100001);
        assertUpdateError(token, "/v1/menus/999999", updateValidBody(), 100004, seq);
    }

    private void assertStatusConstraints(String token) {
        int[] seq = {0};
        assertStatusError(token, "/v1/menus/abc", statusValidBody(), 100001, seq);
        assertStatusError(token, "/v1/menus/0", statusValidBody(), 100001, seq);
        assertStatusError(token, "/v1/menus/1", without(statusValidBody(), "enableStatus"), 100001, seq);
        assertStatusError(token, "/v1/menus/1", with(statusValidBody(), "enableStatus", "OTHER"), 100001, seq);
        assertStatusError(token, "/v1/menus/1", without(statusValidBody(), "version"), 100001, seq);
        assertStatusError(token, "/v1/menus/1", with(statusValidBody(), "version", -1), 100001, seq);
        assertError(requestJson(
                "PUT", "/v1/menus/1/status", statusValidBody(), token, idempotencyHeaders("SHORT")),
                400, 100001);
        assertError(requestJson("PUT", "/v1/menus/1/status", statusValidBody(), token, null), 400, 100001);
        assertStatusError(token, "/v1/menus/999999", statusValidBody(), 100004, seq);
    }

    private void assertDeleteConstraints(String token) {
        assertError(requestJson(
                "DELETE", "/v1/menus/abc?version=0", null, token, idempotencyHeaders("CONTRACT-DEL-01")),
                400, 100001);
        assertError(requestJson(
                "DELETE", "/v1/menus/0?version=0", null, token, idempotencyHeaders("CONTRACT-DEL-02")),
                400, 100001);
        assertError(requestJson(
                "DELETE", "/v1/menus/1", null, token, idempotencyHeaders("CONTRACT-DEL-03")), 400, 100001);
        assertError(requestJson(
                "DELETE", "/v1/menus/1?version=-1", null, token, idempotencyHeaders("CONTRACT-DEL-04")),
                400, 100001);
        assertError(requestJson(
                "DELETE", "/v1/menus/1?version=abc", null, token, idempotencyHeaders("CONTRACT-DEL-05")),
                400, 100001);
        assertError(requestJson(
                "DELETE", "/v1/menus/1?version=0", null, token, idempotencyHeaders("SHORT")), 400, 100001);
        assertError(requestJson(
                "DELETE", "/v1/menus/1?version=0", null, token, null), 400, 100001);
        assertError(requestJson(
                "DELETE", "/v1/menus/999999?version=0", null, token, idempotencyHeaders("CONTRACT-DEL-06")),
                404, 100004);
    }

    private void assertCreateError(String token, Map<String, Object> body, int code, int[] seq) {
        seq[0]++;
        HttpResult result = requestJson(
                "POST", "/v1/menus", body, token, idempotencyHeaders("CONTRACT-CREATE-" + seq[0]));
        assertError(result, code == 100001 ? 400 : code == 140004 || code == 140001 || code == 140005
                || code == 140012 ? 400 : 409, code);
    }

    private void assertUpdateError(
            String token, String path, Map<String, Object> body, int code, int[] seq) {
        seq[0]++;
        HttpResult result = requestJson(
                "PUT", path, body, token, idempotencyHeaders("CONTRACT-UPDATE-" + seq[0]));
        assertError(result, code == 100004 ? 404 : 400, code);
    }

    private void assertStatusError(
            String token, String path, Map<String, Object> body, int code, int[] seq) {
        seq[0]++;
        HttpResult result = requestJson(
                "PUT", path + "/status", body, token, idempotencyHeaders("CONTRACT-STATUS-" + seq[0]));
        assertError(result, code == 100004 ? 404 : 400, code);
    }

    private Map<String, Object> createValidBody() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("parentId", "0");
        body.put("menuName", "契约目录");
        body.put("menuType", "DIRECTORY");
        body.put("permissionCode", null);
        body.put("displayOrder", 1);
        body.put("enableStatus", "ENABLED");
        return body;
    }

    private Map<String, Object> updateValidBody() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("parentId", "0");
        body.put("menuName", "不存在节点");
        body.put("menuType", "DIRECTORY");
        body.put("permissionCode", null);
        body.put("displayOrder", 1);
        body.put("enableStatus", "ENABLED");
        body.put("version", 0);
        return body;
    }

    private Map<String, Object> statusValidBody() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("enableStatus", "DISABLED");
        body.put("version", 0);
        return body;
    }

    private Map<String, Object> with(Map<String, Object> source, String key, Object value) {
        Map<String, Object> copy = new LinkedHashMap<>(source);
        copy.put(key, value);
        return copy;
    }

    private Map<String, Object> without(Map<String, Object> source, String key) {
        Map<String, Object> copy = new LinkedHashMap<>(source);
        copy.remove(key);
        return copy;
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

    private String schemaRef(Map<String, Object> operation) {
        Map<String, Object> requestBody = asMap(operation.get("requestBody"));
        Map<String, Object> content = asMap(requestBody.get("content"));
        Map<String, Object> json = asMap(content.get("application/json"));
        return String.valueOf(asMap(json.get("schema")).get("$ref"));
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
