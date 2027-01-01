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

import com.riccon.rbac.platform.AbstractIntegrationTest.HttpResult;
import com.riccon.rbac.user.AbstractUserIntegrationTest;

/**
 * API-RBAC-002 用户管理文档与 OpenAPI 3.1 契约一致性及运行时鉴权/参数边界测试（TC-USER-01-027）。
 */
class Api002UserContractTest extends AbstractUserIntegrationTest {

    private static final String DOC_REL = "docs/design/rbac/rbac-api-002-user-revised.md";
    private static final String OPENAPI_REL = "docs/design/rbac/rbac-api-002-user-revised.openapi.yaml";

    @Test
    @Tag("AC-USER-01-03")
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
        for (int i = 1; i <= 8; i++) {
            assertThat(doc).contains(String.format("API-RBAC-002-%02d", i));
        }
        assertThat(doc).contains("IF-USER-09", "IF-USER-10", "IF-USER-11", "IF-USER-12",
                "sys:user:list", "sys:user:create", "sys:user:update", "sys:user:status",
                "sys:user:reset-password", "sys:user:delete", "sys:sensitive-data:view",
                "120001", "120002", "120003", "120004", "120005", "120006", "120007", "120008", "120009");
        Map<String, Object> paths = asMap(openApi.get("paths"));
        assertThat(paths).containsOnlyKeys(
                "/v1/users", "/v1/users/{userId}", "/v1/users/{userId}/status",
                "/v1/users/{userId}/password-reset", "/v1/users/{userId}/full-info");
        assertThat(asMap(paths.get("/v1/users"))).containsOnlyKeys("get", "post");
        assertThat(asMap(paths.get("/v1/users/{userId}"))).containsOnlyKeys("get", "put", "delete");
        assertOperation(asMap(asMap(paths.get("/v1/users")).get("get")), "listUsers", "sys:user:list", false);
        assertOperation(asMap(asMap(paths.get("/v1/users")).get("post")), "createUser", "sys:user:create", true);
        assertOperation(asMap(asMap(paths.get("/v1/users/{userId}")).get("get")), "getUserDetail", "sys:user:list", false);
        assertOperation(asMap(asMap(paths.get("/v1/users/{userId}")).get("put")), "updateUser", "sys:user:update", true);
        assertOperation(asMap(asMap(paths.get("/v1/users/{userId}")).get("delete")), "deleteUser", "sys:user:delete", true);
        assertOperation(asMap(asMap(paths.get("/v1/users/{userId}/status")).get("put")),
                "updateUserStatus", "sys:user:status", true);
        assertOperation(asMap(asMap(paths.get("/v1/users/{userId}/password-reset")).get("post")),
                "resetUserPassword", "sys:user:reset-password", true);
        assertOperation(asMap(asMap(paths.get("/v1/users/{userId}/full-info")).get("post")),
                "getUserFullInfo", "sys:sensitive-data:view", false);
        assertThat(doc).doesNotContain("x-idempotent: true").doesNotContain("/openapi.json");
        Map<String, Object> schemas = asMap(asMap(openApi.get("components")).get("schemas"));
        assertThat(asList(asMap(schemas.get("UserItem")).get("required"))).contains(
                "userId", "loginAccount", "realName", "deptId", "deptName", "roles",
                "enableStatus", "isInitialAdmin", "version", "createTime", "updateTime");
        assertThat(asList(asMap(schemas.get("CreateUserRequest")).get("required")))
                .containsExactlyInAnyOrder("loginAccount", "realName", "initialPassword");
        assertThat(asList(asMap(schemas.get("UpdateUserRequest")).get("required")))
                .containsExactlyInAnyOrder("realName", "roleIds", "enableStatus", "version");
        assertThat(asList(asMap(schemas.get("ResetUserPasswordRequest")).get("required")))
                .containsExactlyInAnyOrder("newPassword", "version");
        assertRuntimeGuards();
    }

    private void assertOperation(
            Map<String, Object> operation, String operationId, String permission, boolean idempotent) {
        assertThat(operation.get("operationId")).isEqualTo(operationId);
        assertThat(operation.get("x-required-permission")).isEqualTo(permission);
        if (idempotent) {
            assertThat(operation.get("x-idempotent")).isEqualTo(true);
        } else {
            assertThat(operation.get("x-idempotent")).isNotEqualTo(true);
        }
    }

    private void assertRuntimeGuards() {
        Map<String, Object> body = createUserBody("contract_user", "契约用户", "1", List.of(), PWD_VALID_8);
        assertError(request("POST", "/v1/users", body, null, idempotency("CONTRACT-USER-KEY")),
                401, 100002, "未认证或凭证已过期");
        assertError(getUsers(null, null), 401, 100002, "未认证或凭证已过期");
        String noPerm = loginTokenSeed("contract_noperm");
        assertError(getUsers(noPerm, null), 403, 100003, "无操作权限");
        assertError(request("POST", "/v1/users", body, noPerm, idempotency("CONTRACT-USER-KEY2")),
                403, 100003, "无操作权限");
        String admin = loginAsAdmin("contract_admin", 1L, 1, false,
                PERM_LIST, PERM_CREATE, PERM_UPDATE, PERM_STATUS, PERM_RESET, PERM_DELETE, PERM_SENSITIVE);
        assertError(getUsers(admin, "pageNum=0"), 400, 100001, "请求参数不合法");
        assertError(getUsers(admin, "pageSize=201"), 400, 100001, "请求参数不合法");
        assertError(getUsers(admin, "enableStatus=OTHER"), 400, 100001, "请求参数不合法");
        assertError(request("POST", "/v1/users/999999/full-info", null, admin, null), 404, 100004, "资源不存在");
    }

    private String loginTokenSeed(String account) {
        long id = seedUserSimple(account, account + "_NAME", 1, PWD_VALID_8);
        return loginToken(account, PWD_VALID_8);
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
