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

import com.riccon.rbac.config.dict.AbstractDictIntegrationTest;
import com.riccon.rbac.platform.AbstractIntegrationTest.HttpResult;

/**
 * API-RBAC-006 文档与 OpenAPI 3.1 契约一致性及字典接口运行时参数/权限边界测试（TC-CONFIG-01-024）。
 */
class Api006ConfigContractTest extends AbstractDictIntegrationTest {

    private static final String DOC_REL = "docs/design/rbac/rbac-api-006-config-revised-v2.md";
    private static final String OPENAPI_REL = "docs/design/rbac/rbac-api-006-config-revised-v2.openapi.yaml";

    @Test
    @Tag("AC-CONFIG-01-01")
    void openapiMatchesApiDoc() throws IOException {
        Path repoRoot = locateRepoRoot();
        String doc = Files.readString(repoRoot.resolve(DOC_REL), StandardCharsets.UTF_8);
        String yamlText = Files.readString(repoRoot.resolve(OPENAPI_REL), StandardCharsets.UTF_8);
        Map<String, Object> openApi = new Yaml().load(yamlText);

        assertThat(openApi.get("openapi")).isEqualTo("3.1.0");
        Map<String, Object> info = asMap(openApi.get("info"));
        assertThat(info.get("version")).isEqualTo("1.2.0");
        assertThat(info.get("x-api-doc")).isEqualTo(DOC_REL);
        assertThat(asList(info.get("x-envelope-fields"))).containsExactly("code", "message", "data", "traceId");
        for (int i = 1; i <= 17; i++) {
            assertThat(doc).contains(String.format("API-RBAC-006-%02d", i));
        }
        assertThat(doc).contains("IF-CONFIG-01", "IF-CONFIG-10", "IF-CONFIG-17",
                "sys:dict:list", "sys:dict:create", "sys:dict:update", "sys:dict:delete", "sys:dict:read",
                "sys:param:list", "sys:param:create", "sys:param:update", "sys:param:delete",
                "sys:param:status", "sys:param:read",
                "160001", "160002", "160003", "160004", "160005", "160006", "160007", "160008", "160014");

        Map<String, Object> paths = asMap(openApi.get("paths"));
        assertThat(paths).containsKeys(
                "/v1/dict-types", "/v1/dict-types/{dictTypeId}", "/v1/dict-types/{dictTypeId}/items",
                "/v1/dict-items/{dictItemId}", "/v1/dictionaries/{dictTypeCode}/items",
                "/v1/params", "/v1/params/{paramId}", "/v1/params/{paramId}/status",
                "/v1/params/by-code/{paramCode}");
        assertOperation(paths, "/v1/dict-types", "get", "listDictTypes", "sys:dict:list", false);
        assertOperation(paths, "/v1/dict-types", "post", "createDictType", "sys:dict:create", true);
        assertOperation(paths, "/v1/dict-types/{dictTypeId}", "get", "getDictTypeDetail", "sys:dict:list", false);
        assertOperation(paths, "/v1/dict-types/{dictTypeId}", "put", "updateDictType", "sys:dict:update", true);
        assertOperation(paths, "/v1/dict-types/{dictTypeId}", "delete", "deleteDictType", "sys:dict:delete", true);
        assertOperation(paths, "/v1/dict-types/{dictTypeId}/items", "get", "listDictItems", "sys:dict:list", false);
        assertOperation(paths, "/v1/dict-types/{dictTypeId}/items", "post", "createDictItem", "sys:dict:create", true);
        assertOperation(paths, "/v1/dict-items/{dictItemId}", "put", "updateDictItem", "sys:dict:update", true);
        assertOperation(paths, "/v1/dict-items/{dictItemId}", "delete", "deleteDictItem", "sys:dict:delete", true);
        assertOperation(paths, "/v1/dictionaries/{dictTypeCode}/items", "get", "getEnabledDictItems",
                "sys:dict:read", false);
        assertOperation(paths, "/v1/params", "get", "listParams", "sys:param:list", false);
        assertOperation(paths, "/v1/params", "post", "createParam", "sys:param:create", true);
        assertOperation(paths, "/v1/params/{paramId}", "get", "getParamDetail", "sys:param:list", false);
        assertOperation(paths, "/v1/params/{paramId}", "put", "updateParam", "sys:param:update", true);
        assertOperation(paths, "/v1/params/{paramId}", "delete", "deleteParam", "sys:param:delete", true);
        assertOperation(paths, "/v1/params/{paramId}/status", "put", "updateParamStatus",
                "sys:param:status", true);
        assertOperation(paths, "/v1/params/by-code/{paramCode}", "get", "getParamByCode",
                "sys:param:read", false);

        Map<String, Object> schemas = asMap(asMap(openApi.get("components")).get("schemas"));
        assertThat(asList(asMap(schemas.get("DictTypeItem")).get("required")))
                .containsExactlyInAnyOrder("dictTypeId", "dictCode", "dictName", "enableStatus", "remark", "version");
        assertThat(asList(asMap(schemas.get("DictTypePage")).get("required")))
                .containsExactlyInAnyOrder("total", "list");
        assertThat(asList(asMap(schemas.get("CreateDictTypeRequest")).get("required"))).contains("dictCode", "dictName");
        assertThat(asList(asMap(schemas.get("UpdateDictTypeRequest")).get("required")))
                .contains("dictName", "enableStatus", "version");
        assertThat(asList(asMap(schemas.get("DictItemItem")).get("required"))).containsExactlyInAnyOrder(
                "dictItemId", "dictTypeId", "itemValue", "itemLabel", "displayOrder", "enableStatus", "version");
        assertThat(asList(asMap(schemas.get("CreateDictItemRequest")).get("required")))
                .contains("itemValue", "itemLabel", "displayOrder");
        assertThat(asList(asMap(schemas.get("UpdateDictItemRequest")).get("required")))
                .contains("itemValue", "itemLabel", "displayOrder", "enableStatus", "version");
        assertThat(asList(asMap(schemas.get("EnabledDictItem")).get("required")))
                .containsExactlyInAnyOrder("itemValue", "itemLabel", "displayOrder");
        Map<String, Object> listItemsGet = asMap(asMap(paths.get("/v1/dict-types/{dictTypeId}/items")).get("get"));
        assertThat(listItemsGet.toString()).contains("itemLabel", "itemValue");

        assertRuntimeGuards();
    }

    private void assertRuntimeGuards() {
        assertError(getDictTypes(null, null), 401, 100002, "未认证或凭证已过期");
        assertError(getDictTypeDetail(null, "1"), 401, 100002, "未认证或凭证已过期");
        assertError(createDictType(null, body("dictCode", "a", "dictName", "A"), "IDEM-CONTRACT-401"),
                401, 100002, "未认证或凭证已过期");
        assertError(updateDictType(null, "1", body("dictName", "A", "enableStatus", "ENABLED", "version", 0),
                "IDEM-CONTRACT-402"), 401, 100002, "未认证或凭证已过期");
        assertError(deleteDictType(null, "1", 0, "IDEM-CONTRACT-403"), 401, 100002, "未认证或凭证已过期");
        assertError(listDictItems(null, "1", null), 401, 100002, "未认证或凭证已过期");
        assertError(createDictItem(null, "1", body("itemValue", "1", "itemLabel", "启用", "displayOrder", 1),
                "IDEM-CONTRACT-404"), 401, 100002, "未认证或凭证已过期");
        assertError(updateDictItem(null, "1", body("itemValue", "1", "itemLabel", "启用", "displayOrder", 1,
                "enableStatus", "ENABLED", "version", 0), "IDEM-CONTRACT-405"), 401, 100002, "未认证或凭证已过期");
        assertError(deleteDictItem(null, "1", 0, "IDEM-CONTRACT-406"), 401, 100002, "未认证或凭证已过期");
        assertError(getEnabledDictItems(null, "user_status", null), 401, 100002, "未认证或凭证已过期");

        String plain = loginWithPermissions("contract_noperm", PERMISSION_READ);
        assertError(getDictTypes(plain, null), 403, 100003, "无操作权限");
        assertError(getDictTypeDetail(plain, "1"), 403, 100003, "无操作权限");
        assertError(createDictType(plain, body("dictCode", "c1", "dictName", "契约"), "IDEM-CONTRACT-407"),
                403, 100003, "无操作权限");
        assertError(updateDictType(plain, "1", body("dictName", "契约", "enableStatus", "ENABLED", "version", 0),
                "IDEM-CONTRACT-408"), 403, 100003, "无操作权限");
        assertError(deleteDictType(plain, "1", 0, "IDEM-CONTRACT-409"), 403, 100003, "无操作权限");
        assertError(listDictItems(plain, "1", null), 403, 100003, "无操作权限");

        String admin = loginWithPermissions("contract_dict_admin", PERMISSION_LIST, PERMISSION_CREATE,
                PERMISSION_UPDATE, PERMISSION_DELETE, PERMISSION_READ);
        assertError(getDictTypes(admin, "pageNum=0"), 400, 100001, "请求参数不合法");
        assertError(getDictTypes(admin, "pageSize=201"), 400, 100001, "请求参数不合法");
        assertError(getDictTypes(admin, "pageNum=52&pageSize=200"), 400, 100001, "请求参数不合法");
        assertError(getDictTypes(admin, "enableStatus=OTHER"), 400, 100001, "请求参数不合法");
        assertError(getDictTypeDetail(admin, "abc"), 400, 100001, "请求参数不合法");
        assertError(deleteDictType(admin, "1", null, "IDEM-CONTRACT-410"), 400, 100001, "请求参数不合法");
        assertError(listDictItems(admin, "1", "itemLabel=" + "x".repeat(129)), 400, 100001, "请求参数不合法");
        assertError(listDictItems(admin, "1", "itemValue=" + "x".repeat(101)), 400, 100001, "请求参数不合法");
        assertError(getEnabledDictItems(admin, "unknown_code", "pageSize=201"), 400, 100001, "请求参数不合法");
        assertError(createDictType(admin, body("dictCode", "contract_missing_key", "dictName", "契约"), null),
                400, 100001, "请求参数不合法");
        assertError(createDictType(admin, body("dictCode", "contract_bad_status", "dictName", "契约",
                "enableStatus", "PAUSED"), "IDEM-CONTRACT-411"), 400, 160008, "状态取值非法");
    }

    private void assertOperation(Map<String, Object> paths, String path, String method, String operationId,
            String permission, boolean idempotent) {
        Map<String, Object> operation = asMap(asMap(paths.get(path)).get(method));
        assertThat(operation.get("operationId")).isEqualTo(operationId);
        assertThat(operation.get("x-required-permission")).isEqualTo(permission);
        if (idempotent) {
            assertThat(operation.get("x-idempotent")).isEqualTo(true);
        } else {
            assertThat(operation.get("x-idempotent")).isNotEqualTo(true);
        }
    }

    private void assertError(HttpResult result, int status, int code, String message) {
        assertApiError(result, status, code, message);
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
