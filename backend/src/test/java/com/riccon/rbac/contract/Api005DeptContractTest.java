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

import com.riccon.rbac.dept.AbstractDeptIntegrationTest;

/**
 * API-RBAC-005 部门管理接口文档、OpenAPI 3.1 契约一致性与运行时参数/鉴权约束测试（TC-DEPT-01-020）。
 */
class Api005DeptContractTest extends AbstractDeptIntegrationTest {

    private static final String DOC_REL = "docs/design/rbac/rbac-api-005-dept-revised.md";
    private static final String OPENAPI_REL = "docs/design/rbac/rbac-api-005-dept-revised.openapi.yaml";

    @Test
    @Tag("AC-DEPT-01-01")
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
                "API-RBAC-005-01", "API-RBAC-005-02", "API-RBAC-005-03", "API-RBAC-005-04",
                "/v1/depts", "/v1/depts/{deptId}", "getDeptTree", "createDept", "updateDept", "deleteDept",
                "IF-DEPT-05", "IF-DEPT-06", "sys:dept:list", "sys:dept:create", "sys:dept:update", "sys:dept:delete",
                "150001", "150002", "150003", "150004", "150005", "150006", "150007", "150008", "150009",
                "Idempotency-Key", "Idempotent-Replay");
    }

    private void assertOperationsAndPermissions(Map<String, Object> openApi, String docText) {
        Map<String, Object> paths = asMap(openApi.get("paths"));
        assertThat(paths).containsOnlyKeys("/v1/depts", "/v1/depts/{deptId}");
        Map<String, Object> deptsPath = asMap(paths.get("/v1/depts"));
        assertThat(deptsPath).containsOnlyKeys("get", "post");
        Map<String, Object> deptIdPath = asMap(paths.get("/v1/depts/{deptId}"));
        assertThat(deptIdPath).containsOnlyKeys("put", "delete");

        Map<String, Object> getOp = asMap(deptsPath.get("get"));
        assertThat(getOp.get("operationId")).isEqualTo("getDeptTree");
        assertThat(getOp.get("x-required-permission")).isEqualTo("sys:dept:list");
        assertThat(getOp.get("x-idempotent")).isNotEqualTo(true);
        assertThat(asIntList(getOp.get("x-error-codes")))
                .containsExactlyInAnyOrder(100002, 100003, 100007, 100500, 110006, 110007);
        assertThat(docText).contains("GET /v1/depts", "DeptTreeResult", "DeptTreeNode");

        Map<String, Object> postOp = asMap(deptsPath.get("post"));
        assertThat(postOp.get("operationId")).isEqualTo("createDept");
        assertThat(postOp.get("x-required-permission")).isEqualTo("sys:dept:create");
        assertThat(postOp.get("x-idempotent")).isEqualTo(true);
        assertThat(asIntList(postOp.get("x-error-codes")))
                .containsExactlyInAnyOrder(
                        100001, 100002, 100003, 100005, 100006, 100007, 100500,
                        110006, 110007, 150001, 150002, 150003);
        assertThat(asList(postOp.get("x-idempotency-fingerprint")))
                .containsExactly("parentId", "deptName", "displayOrder", "remark");
        assertThat(asList(postOp.get("x-idempotency-response-snapshot")))
                .containsExactly("deptId", "version");
        assertIdempotencyContract(postOp);
        assertThat(schemaRef(postOp)).endsWith("/CreateDeptRequest");
        assertThat(docText).contains("POST /v1/depts", "CreateDeptRequest", "DeptIdVersion");

        Map<String, Object> putOp = asMap(deptIdPath.get("put"));
        assertThat(putOp.get("operationId")).isEqualTo("updateDept");
        assertThat(putOp.get("x-required-permission")).isEqualTo("sys:dept:update");
        assertThat(putOp.get("x-idempotent")).isEqualTo(true);
        assertThat(asIntList(putOp.get("x-error-codes")))
                .containsExactlyInAnyOrder(
                        100001, 100002, 100003, 100004, 100005, 100006, 100007, 100500,
                        110006, 110007, 150001, 150002, 150003, 150005, 150009);
        assertThat(asList(putOp.get("x-idempotency-fingerprint")))
                .containsExactly("deptId(path)", "parentId", "deptName", "displayOrder", "remark", "version");
        assertThat(asList(putOp.get("x-idempotency-response-snapshot")))
                .containsExactly("deptId", "version");
        assertIdempotencyContract(putOp);
        assertThat(schemaRef(putOp)).endsWith("/UpdateDeptRequest");
        assertPathParameter(putOp, "deptId");
        assertThat(docText).contains("PUT /v1/depts/{deptId}", "UpdateDeptRequest");

        Map<String, Object> deleteOp = asMap(deptIdPath.get("delete"));
        assertThat(deleteOp.get("operationId")).isEqualTo("deleteDept");
        assertThat(deleteOp.get("x-required-permission")).isEqualTo("sys:dept:delete");
        assertThat(deleteOp.get("x-idempotent")).isEqualTo(true);
        assertThat(asIntList(deleteOp.get("x-error-codes")))
                .containsExactlyInAnyOrder(
                        100001, 100002, 100003, 100004, 100005, 100006, 100007, 100500,
                        110006, 110007, 150004, 150006, 150007, 150008);
        assertThat(asList(deleteOp.get("x-idempotency-fingerprint")))
                .containsExactly("deptId(path)", "version");
        assertThat(asList(deleteOp.get("x-idempotency-response-snapshot"))).isEmpty();
        assertIdempotencyContract(deleteOp);
        assertPathParameter(deleteOp, "deptId");
        Map<String, Object> versionParam = findParameter(deleteOp, "version");
        assertThat(versionParam.get("in")).isEqualTo("query");
        assertThat(versionParam.get("required")).isEqualTo(true);
        Map<String, Object> versionSchema = asMap(versionParam.get("schema"));
        assertThat(versionSchema.get("type")).isEqualTo("integer");
        assertThat(versionSchema.get("minimum")).isEqualTo(0);
        assertThat(docText).contains("DELETE /v1/depts/{deptId}");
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
        Map<String, Object> headers = asMap(okResponse.get("headers"));
        assertThat(headers).containsKey("Idempotent-Replay");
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
        Map<String, Object> node = asMap(schemas.get("DeptTreeNode"));
        assertThat(asList(node.get("required"))).containsExactlyInAnyOrder(
                "deptId", "parentId", "deptName", "displayOrder", "remark",
                "isRoot", "version", "createTime", "children");
        assertThat(asMap(node.get("properties"))).containsKeys(
                "deptId", "parentId", "deptName", "displayOrder", "remark",
                "isRoot", "version", "createTime", "children");
        Map<String, Object> tree = asMap(schemas.get("DeptTreeResult"));
        assertThat(asList(tree.get("required"))).containsExactly("depts");

        Map<String, Object> create = asMap(schemas.get("CreateDeptRequest"));
        assertThat(asList(create.get("required")))
                .containsExactlyInAnyOrder("parentId", "deptName", "displayOrder");
        assertThat(create.get("additionalProperties")).isEqualTo(false);
        Map<String, Object> createProps = asMap(create.get("properties"));
        assertThat(createProps).containsKeys("parentId", "deptName", "displayOrder", "remark");
        assertThat(asMap(createProps.get("parentId")).get("pattern")).isEqualTo("^(0|[1-9][0-9]*)$");
        assertThat(asMap(createProps.get("deptName")).get("maxLength")).isEqualTo(64);
        assertThat(asMap(createProps.get("remark")).get("maxLength")).isEqualTo(500);

        Map<String, Object> update = asMap(schemas.get("UpdateDeptRequest"));
        assertThat(asList(update.get("required")))
                .containsExactlyInAnyOrder("parentId", "deptName", "displayOrder", "version");
        assertThat(update.get("additionalProperties")).isEqualTo(false);
        Map<String, Object> updateProps = asMap(update.get("properties"));
        assertThat(updateProps).containsKeys("parentId", "deptName", "displayOrder", "remark", "version");
        assertThat(asMap(updateProps.get("parentId")).get("pattern")).isEqualTo("^(0|[1-9][0-9]*)$");
        assertThat(asMap(updateProps.get("version")).get("minimum")).isEqualTo(0);

        Map<String, Object> idVersion = asMap(schemas.get("DeptIdVersion"));
        assertThat(asList(idVersion.get("required"))).containsExactlyInAnyOrder("deptId", "version");
    }

    private void assertRuntimeAuthAndParameterConstraints() {
        String adminToken = loginAs(
                "admin_contract", PERMISSION_LIST, PERMISSION_CREATE, PERMISSION_UPDATE, PERMISSION_DELETE);
        String noPermissionToken = loginAs("lisi_contract");
        assertUnauthenticatedAndForbidden(noPermissionToken);
        assertCreateParameterConstraints(adminToken);
        assertUpdateParameterConstraints(adminToken);
        assertDeleteParameterConstraints(adminToken);
        assertThat(activeDeptCount()).isEqualTo(1);
    }

    private void assertUnauthenticatedAndForbidden(String noPermissionToken) {
        Map<String, Object> validCreate = new LinkedHashMap<>();
        validCreate.put("parentId", ROOT_DEPT_ID);
        validCreate.put("deptName", "契约部门");
        validCreate.put("displayOrder", 1);
        Map<String, Object> validUpdate = new LinkedHashMap<>();
        validUpdate.put("parentId", ROOT_DEPT_ID);
        validUpdate.put("deptName", "契约部门");
        validUpdate.put("displayOrder", 1);
        validUpdate.put("version", 0);

        assertError(requestJson("GET", "/v1/depts", null, null, null), 401, 100002);
        assertError(requestJson("POST", "/v1/depts", validCreate, null, idempotencyHeaders("KEY-NOAUTH-POST")),
                401, 100002);
        assertError(requestJson("PUT", "/v1/depts/1", validUpdate, null, idempotencyHeaders("KEY-NOAUTH-PUT")),
                401, 100002);
        assertError(requestJson("DELETE", "/v1/depts/1?version=0", null, null, idempotencyHeaders("KEY-NOAUTH-DEL")),
                401, 100002);

        assertError(getDepts(noPermissionToken), 403, 100003);
        assertError(requestJson(
                "POST", "/v1/depts", validCreate, noPermissionToken, idempotencyHeaders("KEY-NOPERM-POST")),
                403, 100003);
        assertError(requestJson(
                "PUT", "/v1/depts/1", validUpdate, noPermissionToken, idempotencyHeaders("KEY-NOPERM-PUT")),
                403, 100003);
        assertError(requestJson(
                "DELETE", "/v1/depts/1?version=0", null, noPermissionToken, idempotencyHeaders("KEY-NOPERM-DEL")),
                403, 100003);
    }

    private void assertCreateParameterConstraints(String token) {
        assertError(requestJson("POST", "/v1/depts", Map.of(), token, idempotencyHeaders("KEY-BAD-POST-01")),
                400, 100001);
        assertError(postCreate(token, Map.of("deptName", "部门", "displayOrder", 1), "KEY-BAD-POST-02"),
                400, 100001);
        assertError(postCreate(token, createBody(ROOT_DEPT_ID, null, 1, null), "KEY-BAD-POST-03"), 400, 100001);
        assertError(postCreate(token, createBody(ROOT_DEPT_ID, "部".repeat(65), 1, null), "KEY-BAD-POST-04"),
                400, 100001);
        assertError(postCreate(token, createBody(ROOT_DEPT_ID, "部门", null, null), "KEY-BAD-POST-05"), 400, 100001);
        assertError(postCreate(token, createBody("abc", "部门", 1, null), "KEY-BAD-POST-06"), 400, 100001);
        assertError(postCreate(token, createBody("-1", "部门", 1, null), "KEY-BAD-POST-07"), 400, 100001);
        assertError(postCreate(token, createBody(ROOT_DEPT_ID, "部门", 1, "备".repeat(501)), "KEY-BAD-POST-08"),
                400, 100001);
        assertError(createDept(token, ROOT_DEPT_ID, "部门", 1, "", null), 400, 100001);
        assertError(createDept(token, "0", "第二根部门", 1, "", "KEY-BAD-POST-09"), 400, 150002);
        assertError(createDept(token, ROOT_DEPT_ID, "零顺序", 0, "", "KEY-BAD-POST-10"), 400, 150003);
    }

    private void assertUpdateParameterConstraints(String token) {
        assertError(requestJson("PUT", "/v1/depts/abc", updateBody("1", "部门", 1, "", 0), token,
                idempotencyHeaders("KEY-BAD-PUT-01")), 400, 100001);
        assertError(requestJson("PUT", "/v1/depts/0", updateBody("1", "部门", 1, "", 0), token,
                idempotencyHeaders("KEY-BAD-PUT-02")), 400, 100001);
        Map<String, Object> missingParent = updateBody(ROOT_DEPT_ID, "部门", 1, "", 0);
        missingParent.remove("parentId");
        assertError(requestJson("PUT", "/v1/depts/1", missingParent, token, idempotencyHeaders("KEY-BAD-PUT-03")),
                400, 100001);
        Map<String, Object> openMap = updateBody(ROOT_DEPT_ID, "部门", 1, "", 0);
        openMap.remove("version");
        assertError(requestJson("PUT", "/v1/depts/1", openMap, token, idempotencyHeaders("KEY-BAD-PUT-04")),
                400, 100001);
        assertError(requestJson("PUT", "/v1/depts/1", updateBody(ROOT_DEPT_ID, "部门", 1, "", -1), token,
                idempotencyHeaders("KEY-BAD-PUT-05")), 400, 100001);
        assertError(requestJson("PUT", "/v1/depts/1", updateBody(ROOT_DEPT_ID, " ", 1, "", 0), token,
                idempotencyHeaders("KEY-BAD-PUT-06")), 400, 100001);
        assertError(requestJson("PUT", "/v1/depts/1", updateBody(ROOT_DEPT_ID, "部".repeat(65), 1, "", 0), token,
                idempotencyHeaders("KEY-BAD-PUT-07")), 400, 100001);
        assertError(requestJson("PUT", "/v1/depts/1", updateBody(ROOT_DEPT_ID, "部门", 1, "备".repeat(501), 0), token,
                idempotencyHeaders("KEY-BAD-PUT-08")), 400, 100001);
        assertError(requestJson("PUT", "/v1/depts/1", updateBody(ROOT_DEPT_ID, "部门", 1, "", 0), token, null),
                400, 100001);
        assertError(requestJson("PUT", "/v1/depts/1", updateBody("0", "根部门", 0, "", 0), token,
                idempotencyHeaders("KEY-BAD-PUT-09")), 400, 150003);
        assertError(requestJson("PUT", "/v1/depts/1", updateBody("0", "根部门", -1, "", 0), token,
                idempotencyHeaders("KEY-BAD-PUT-10")), 400, 150003);
        assertError(requestJson("PUT", "/v1/depts/999999", updateBody(ROOT_DEPT_ID, "部门", 1, "", 0), token,
                idempotencyHeaders("KEY-BAD-PUT-11")), 404, 100004);
    }

    private void assertDeleteParameterConstraints(String token) {
        assertError(requestJson("DELETE", "/v1/depts/abc?version=0", null, token,
                idempotencyHeaders("KEY-BAD-DEL-01")), 400, 100001);
        assertError(requestJson("DELETE", "/v1/depts/0?version=0", null, token,
                idempotencyHeaders("KEY-BAD-DEL-02")), 400, 100001);
        assertError(requestJson("DELETE", "/v1/depts/1", null, token, idempotencyHeaders("KEY-BAD-DEL-03")),
                400, 100001);
        assertError(requestJson("DELETE", "/v1/depts/1?version=-1", null, token,
                idempotencyHeaders("KEY-BAD-DEL-04")), 400, 100001);
        assertError(requestJson("DELETE", "/v1/depts/1?version=abc", null, token,
                idempotencyHeaders("KEY-BAD-DEL-05")), 400, 100001);
        assertError(requestJson("DELETE", "/v1/depts/1?version=0", null, token, null), 400, 100001);
        assertError(requestJson("DELETE", "/v1/depts/999999?version=0", null, token,
                idempotencyHeaders("KEY-BAD-DEL-06")), 404, 100004);
    }

    private HttpResult postCreate(String token, Map<String, Object> body, String key) {
        return requestJson("POST", "/v1/depts", body, token, idempotencyHeaders(key));
    }

    private Map<String, Object> createBody(
            String parentId, String deptName, Integer displayOrder, String remark) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("parentId", parentId);
        body.put("deptName", deptName);
        body.put("displayOrder", displayOrder);
        if (remark != null) {
            body.put("remark", remark);
        }
        return body;
    }

    private Map<String, Object> updateBody(
            String parentId, String deptName, Integer displayOrder, String remark, Integer version) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("parentId", parentId);
        body.put("deptName", deptName);
        body.put("displayOrder", displayOrder);
        body.put("remark", remark);
        body.put("version", version);
        return body;
    }

    private void assertError(HttpResult result, int status, int code) {
        assertThat(result.status()).as("HTTP 状态 body=%s", result.rawBody()).isEqualTo(status);
        assertThat(result.body().path("code").asInt()).as("业务码 body=%s", result.rawBody()).isEqualTo(code);
        assertThat(result.body().path("data").isNull()).isTrue();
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
