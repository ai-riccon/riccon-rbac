package com.riccon.rbac.dept;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/**
 * 部门删除引用约束边界集成测试：覆盖停用用户/角色引用与逻辑删除用户/引用对 150007/150008 的影响。
 */
class DeptDeleteReferenceIT extends AbstractDeptIntegrationTest {

    private static final int OP_DELETE = 3;

    @Test
    @Tag("AC-DEPT-01-07")
    void deleteDeptWithDisabledUserStillRejected() {
        String token = loginAs("admin_delete_disabled_user", PERMISSION_CREATE, PERMISSION_DELETE, PERMISSION_LIST);
        long deptD = createDeptAndGetId(token, ROOT_DEPT_ID, "部门D2", 1, "IDEM-DEL-U-003");
        DeptDeleteReferenceTestSupport.seedUserRow(jdbcTemplate, "user_dept_disabled", deptD, 2, false);

        HttpResult result = deleteDept(token, String.valueOf(deptD), "0", "IDEM-DEL-U-004");

        assertApiError(result, 409, 150007, "存在关联用户，不可删除");
        JsonNode tree = getDepts(token).body().path("data").path("depts");
        assertThat(findNode(tree, String.valueOf(deptD))).isNotNull();
        DeptDeleteReferenceTestSupport.assertFailureAudit(
                operationLogs(deptD, OP_DELETE), deptD, "部门D2", "admin_delete_disabled_user", "存在关联用户");
    }

    @Test
    @Tag("AC-DEPT-01-07")
    void deleteDeptIgnoresLogicallyDeletedUser() {
        String token = loginAs("admin_delete_deleted_user", PERMISSION_CREATE, PERMISSION_DELETE, PERMISSION_LIST);
        long deptD = createDeptAndGetId(token, ROOT_DEPT_ID, "部门D3", 1, "IDEM-DEL-U-005");
        DeptDeleteReferenceTestSupport.seedUserRow(jdbcTemplate, "user_dept_deleted", deptD, 1, true);

        HttpResult result = deleteDept(token, String.valueOf(deptD), "0", "IDEM-DEL-U-006");

        assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().path("code").asInt()).isZero();
        JsonNode tree = getDepts(token).body().path("data").path("depts");
        assertThat(findNode(tree, String.valueOf(deptD))).isNull();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT is_deleted FROM dept_node WHERE id = ?", Integer.class, deptD)).isEqualTo(1);
    }

    @Test
    @Tag("AC-DEPT-01-07")
    void deleteDeptUsedByDisabledRoleDataScopeStillRejected() {
        String token = loginAs("admin_delete_disabled_scope_ref", PERMISSION_CREATE, PERMISSION_DELETE, PERMISSION_LIST);
        long deptE = createDeptAndGetId(token, ROOT_DEPT_ID, "部门E2", 1, "IDEM-DEL-R-003");
        long roleId = DeptDeleteReferenceTestSupport.seedCustomRole(jdbcTemplate, "ROLE_DEPT_SCOPE_DISABLED", 2);
        DeptDeleteReferenceTestSupport.seedRoleDataScope(jdbcTemplate, roleId, deptE, false);

        HttpResult result = deleteDept(token, String.valueOf(deptE), "0", "IDEM-DEL-R-004");

        assertApiError(result, 409, 150008, "被角色数据范围引用，不可删除");
        JsonNode tree = getDepts(token).body().path("data").path("depts");
        assertThat(findNode(tree, String.valueOf(deptE))).isNotNull();
        DeptDeleteReferenceTestSupport.assertFailureAudit(
                operationLogs(deptE, OP_DELETE), deptE, "部门E2", "admin_delete_disabled_scope_ref", "被角色数据范围引用");
    }

    @Test
    @Tag("AC-DEPT-01-07")
    void deleteDeptIgnoresLogicallyDeletedDataScopeReference() {
        String token = loginAs("admin_delete_deleted_scope_ref", PERMISSION_CREATE, PERMISSION_DELETE, PERMISSION_LIST);
        long deptE = createDeptAndGetId(token, ROOT_DEPT_ID, "部门E3", 1, "IDEM-DEL-R-005");
        long roleId = DeptDeleteReferenceTestSupport.seedCustomRole(jdbcTemplate, "ROLE_DEPT_SCOPE_DELETED", 1);
        DeptDeleteReferenceTestSupport.seedRoleDataScope(jdbcTemplate, roleId, deptE, true);

        HttpResult result = deleteDept(token, String.valueOf(deptE), "0", "IDEM-DEL-R-006");

        assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().path("code").asInt()).isZero();
        JsonNode tree = getDepts(token).body().path("data").path("depts");
        assertThat(findNode(tree, String.valueOf(deptE))).isNull();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT is_deleted FROM dept_node WHERE id = ?", Integer.class, deptE)).isEqualTo(1);
    }

    private JsonNode findNode(JsonNode nodes, String deptId) {
        if (nodes == null || !nodes.isArray()) {
            return null;
        }
        for (JsonNode node : nodes) {
            if (deptId.equals(node.path("deptId").asText())) {
                return node;
            }
            JsonNode found = findNode(node.path("children"), deptId);
            if (found != null) {
                return found;
            }
        }
        return null;
    }
}
