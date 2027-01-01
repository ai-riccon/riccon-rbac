package com.riccon.rbac.dept;
import static org.assertj.core.api.Assertions.assertThat;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
/**
 * 部门管理接口集成测试：覆盖 API-RBAC-005-01 至 04、AC-DEPT-01-01 至 06、08 至 14 与
 * TC-DEPT-01-001 至 008、012 至 019、021 至 026。
 */
class DeptApiIT extends AbstractDeptIntegrationTest {
    private static final int MODULE_DEPT = 5;
    private static final int TARGET_DEPT = 4;
    private static final int OP_CREATE = 1;
    private static final int OP_UPDATE = 2;
    private static final int OP_DELETE = 3;
    private static final int RESULT_SUCCESS = 1;
    private static final int RESULT_FAILURE = 2;
    @Test
    @Tag("AC-DEPT-01-01")
    void deptTreeReturnsHierarchyAndSortOrder() {
        String token = loginAs("admin_tree", PERMISSION_LIST, PERMISSION_CREATE);
        HttpResult createA = createDept(token, ROOT_DEPT_ID, "部门A", 1, "备注A", "IDEM-TREE-001");
        HttpResult createB = createDept(token, ROOT_DEPT_ID, "部门B", 2, "备注B", "IDEM-TREE-002");
        assertThat(createA.status()).isEqualTo(200); assertThat(createB.status()).isEqualTo(200);
        String deptAId = createA.body().path("data").path("deptId").asText();
        HttpResult createA1 = createDept(token, deptAId, "部门A1", 1, "", "IDEM-TREE-003");
        assertThat(createA1.status()).isEqualTo(200);
        HttpResult result = getDepts(token);
        assertThat(result.status()).isEqualTo(200); assertThat(result.body().path("code").asInt()).isZero();
        assertThat(result.body().path("message").asText()).isEqualTo("success");
        JsonNode depts = result.body().path("data").path("depts");
        assertThat(depts.isArray()).isTrue(); assertThat(depts.size()).isEqualTo(1);
        JsonNode root = depts.get(0);
        assertThat(root.path("deptId").asText()).isEqualTo("1"); assertThat(root.path("parentId").asText()).isEqualTo("0");
        assertThat(root.path("deptName").asText()).isEqualTo("根部门"); assertThat(root.path("displayOrder").asInt()).isEqualTo(1);
        assertThat(root.path("remark").asText()).isEmpty(); assertThat(root.path("isRoot").asBoolean()).isTrue();
        assertThat(root.path("version").asInt()).isZero(); assertThat(root.path("createTime").asText()).contains("+08:00");
        JsonNode children = root.path("children");
        assertThat(children.isArray()).isTrue(); assertThat(children.size()).isEqualTo(2);
        JsonNode childA = children.get(0);
        JsonNode childB = children.get(1);
        assertThat(childA.path("deptName").asText()).isEqualTo("部门A"); assertThat(childA.path("displayOrder").asInt()).isEqualTo(1);
        assertThat(childA.path("remark").asText()).isEqualTo("备注A"); assertThat(childA.path("parentId").asText()).isEqualTo("1");
        assertThat(childA.path("isRoot").asBoolean()).isFalse(); assertThat(childA.path("version").asInt()).isZero();
        assertThat(childA.path("children").size()).isEqualTo(1); assertThat(childA.path("children").get(0).path("deptName").asText()).isEqualTo("部门A1");
        assertThat(childB.path("deptName").asText()).isEqualTo("部门B"); assertThat(childB.path("displayOrder").asInt()).isEqualTo(2);
        assertThat(childB.path("remark").asText()).isEqualTo("备注B");
    }
    @Test
    @Tag("AC-DEPT-01-02")
    void createDepartmentHierarchySucceedsAndAudits() {
        String token = loginAs("admin_create", PERMISSION_LIST, PERMISSION_CREATE);
        HttpResult createA = createDept(token, ROOT_DEPT_ID, "部门A", 1, "备注A", "IDEM-CREATE-001");
        assertThat(createA.status()).isEqualTo(200); assertThat(createA.body().path("code").asInt()).isZero();
        String deptAId = createA.body().path("data").path("deptId").asText();
        assertThat(deptAId).isNotBlank(); assertThat(createA.body().path("data").path("version").asInt()).isZero();
        HttpResult createB = createDept(token, deptAId, "部门B", 1, "备注B", "IDEM-CREATE-002");
        assertThat(createB.status()).isEqualTo(200); assertThat(createB.body().path("code").asInt()).isZero();
        String deptBId = createB.body().path("data").path("deptId").asText();
        assertThat(deptBId).isNotEqualTo(deptAId);
        HttpResult tree = getDepts(token);
        JsonNode root = tree.body().path("data").path("depts").get(0);
        JsonNode nodeA = root.path("children").get(0);
        assertThat(nodeA.path("deptId").asText()).isEqualTo(deptAId); assertThat(nodeA.path("parentId").asText()).isEqualTo(ROOT_DEPT_ID);
        assertThat(nodeA.path("children").size()).isEqualTo(1); assertThat(nodeA.path("children").get(0).path("deptId").asText()).isEqualTo(deptBId);
        assertThat(nodeA.path("children").get(0).path("parentId").asText()).isEqualTo(deptAId);
        List<Map<String, Object>> logsA = operationLogs(Long.parseLong(deptAId), OP_CREATE);
        List<Map<String, Object>> logsB = operationLogs(Long.parseLong(deptBId), OP_CREATE);
        assertThat(logsA).hasSize(1); assertThat(logsA.get(0).get("result_status")).isEqualTo(RESULT_SUCCESS);
        assertThat(logsA.get(0).get("module_type")).isEqualTo(MODULE_DEPT); assertThat(logsA.get(0).get("target_type")).isEqualTo(TARGET_DEPT);
        assertThat(logsA.get(0).get("operation_type")).isEqualTo(OP_CREATE); assertThat(String.valueOf(logsA.get(0).get("target_name"))).isEqualTo("部门A");
        assertThat(String.valueOf(logsA.get(0).get("change_after"))).contains("部门A", "备注A"); assertThat(logsB).hasSize(1);
        assertThat(logsB.get(0).get("result_status")).isEqualTo(RESULT_SUCCESS); assertThat(String.valueOf(logsB.get(0).get("target_name"))).isEqualTo("部门B");
    }
    @Test
    @Tag("AC-DEPT-01-03")
    void createSiblingDeptDuplicateNameRejected() {
        String token = loginAs("admin_dup_create", PERMISSION_CREATE);
        assertThat(createDept(token, ROOT_DEPT_ID, "部门A", 1, "", "IDEM-DUP-C-001").status()).isEqualTo(200);
        HttpResult duplicate = createDept(token, ROOT_DEPT_ID, "部门A", 2, "", "IDEM-DUP-C-002");
        assertApiError(duplicate, 409, 150001, "同级部门名称已存在");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM dept_node WHERE parent_id = 1 AND dept_name = '部门A' AND is_deleted = 0",
                Integer.class)).isEqualTo(1);
        List<Map<String, Object>> failureLogs = allDeptOperationLogs(OP_CREATE).stream()
                .filter(row -> Integer.valueOf(RESULT_FAILURE).equals(row.get("result_status"))).toList();
        assertThat(failureLogs).hasSize(1); assertThat(String.valueOf(failureLogs.get(0).get("failure_reason"))).contains("同级部门名称已存在");
    }
    @Test
    @Tag("AC-DEPT-01-03")
    void createDeptWithMissingParentRejected() {
        String token = loginAs("admin_missing_parent", PERMISSION_CREATE);
        assertApiError(createDept(token, "999999", "部门X", 1, "", "IDEM-MISS-P-001"),
                400, 150002, "上级部门不存在");
        assertApiError(createDept(token, "0", "第二个根部门", 1, "", "IDEM-MISS-P-002"),
                400, 150002, "上级部门不存在");
        assertThat(activeDeptCount()).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM dept_node WHERE is_root = 1 AND is_deleted = 0", Integer.class)).isEqualTo(1);
        assertThat(allDeptOperationLogs(OP_CREATE).stream()
                .filter(row -> Integer.valueOf(RESULT_FAILURE).equals(row.get("result_status"))).count())
                .isEqualTo(2);
    }
    @Test
    @Tag("AC-DEPT-01-03")
    void createDeptZeroDisplayOrderRejected() {
        String token = loginAs("admin_zero_order", PERMISSION_CREATE);
        assertApiError(createDept(token, ROOT_DEPT_ID, "零顺序部门", 0, "", "IDEM-ZERO-O-001"),
                400, 150003, "显示顺序必须为正整数");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM dept_node WHERE dept_name = '零顺序部门'", Integer.class)).isZero();
    }
    @Test
    @Tag("AC-DEPT-01-04")
    void updateDeptNameOrderRemarkSucceedsWithAudit() {
        String token = loginAs("admin_update", PERMISSION_CREATE, PERMISSION_UPDATE, PERMISSION_LIST);
        HttpResult created = createDept(token, ROOT_DEPT_ID, "部门A", 1, "旧备注", "IDEM-UPD-001");
        assertThat(created.status()).isEqualTo(200);
        long deptId = Long.parseLong(created.body().path("data").path("deptId").asText());
        HttpResult result = updateDept(
                token, String.valueOf(deptId), ROOT_DEPT_ID, "研发部", 3, "新备注", 0, "IDEM-UPD-002");
        assertThat(result.status()).isEqualTo(200); assertThat(result.body().path("code").asInt()).isZero();
        assertThat(result.body().path("data").path("deptId").asText()).isEqualTo(String.valueOf(deptId));
        assertThat(result.body().path("data").path("version").asInt()).isEqualTo(1);
        JsonNode node = findNode(getDepts(token).body().path("data").path("depts"), String.valueOf(deptId));
        assertThat(node).isNotNull(); assertThat(node.path("deptName").asText()).isEqualTo("研发部"); assertThat(node.path("displayOrder").asInt()).isEqualTo(3);
        assertThat(node.path("remark").asText()).isEqualTo("新备注"); assertThat(node.path("version").asInt()).isEqualTo(1);
        List<Map<String, Object>> logs = operationLogs(deptId, OP_UPDATE);
        assertThat(logs).hasSize(1); assertThat(logs.get(0).get("result_status")).isEqualTo(RESULT_SUCCESS);
        assertThat(String.valueOf(logs.get(0).get("change_before"))).contains("部门A", "旧备注");
        assertThat(String.valueOf(logs.get(0).get("change_after"))).contains("研发部", "新备注");
    }
    @Test
    @Tag("AC-DEPT-01-05")
    void moveDeptUnderItsChildRejected() {
        String token = loginAs("admin_cycle", PERMISSION_CREATE, PERMISSION_UPDATE, PERMISSION_LIST);
        long deptA = createDeptAndGetId(token, ROOT_DEPT_ID, "部门A", 1, "IDEM-CYCLE-001");
        long deptB = createDeptAndGetId(token, String.valueOf(deptA), "部门B", 1, "IDEM-CYCLE-002");
        HttpResult result = updateDept(
                token, String.valueOf(deptA), String.valueOf(deptB), "部门A", 1, "", 0, "IDEM-CYCLE-003");
        assertApiError(result, 400, 150009, "不可移动到自身或下级部门");
        JsonNode nodeA = findNode(getDepts(token).body().path("data").path("depts"), String.valueOf(deptA));
        assertThat(nodeA.path("parentId").asText()).isEqualTo(ROOT_DEPT_ID); assertThat(nodeA.path("version").asInt()).isZero();
    }
    @Test
    @Tag("AC-DEPT-01-06")
    void updateDeptSiblingDuplicateNameRejected() {
        String token = loginAs("admin_dup_update", PERMISSION_CREATE, PERMISSION_UPDATE, PERMISSION_LIST);
        long deptA = createDeptAndGetId(token, ROOT_DEPT_ID, "部门A", 1, "IDEM-DUP-U-001");
        createDeptAndGetId(token, ROOT_DEPT_ID, "部门C", 2, "IDEM-DUP-U-002");
        HttpResult result = updateDept(token, String.valueOf(deptA), ROOT_DEPT_ID, "部门C", 1, "", 0, "IDEM-DUP-U-003");
        assertApiError(result, 409, 150001, "同级部门名称已存在");
        JsonNode nodeA = findNode(getDepts(token).body().path("data").path("depts"), String.valueOf(deptA));
        assertThat(nodeA.path("deptName").asText()).isEqualTo("部门A"); assertThat(nodeA.path("version").asInt()).isZero();
    }
    @Test
    @Tag("AC-DEPT-01-07")
    void deleteDeptWithChildrenRejected() {
        String token = loginAs("admin_delete_children", PERMISSION_CREATE, PERMISSION_DELETE, PERMISSION_LIST);
        long deptA = createDeptAndGetId(token, ROOT_DEPT_ID, "部门A", 1, "IDEM-DEL-C-001");
        long deptB = createDeptAndGetId(token, String.valueOf(deptA), "部门B", 1, "IDEM-DEL-C-002");
        HttpResult result = deleteDept(token, String.valueOf(deptA), "0", "IDEM-DEL-C-003");
        assertApiError(result, 409, 150006, "存在下级部门，不可删除");
        JsonNode tree = getDepts(token).body().path("data").path("depts");
        assertThat(findNode(tree, String.valueOf(deptA))).isNotNull(); assertThat(findNode(tree, String.valueOf(deptB))).isNotNull();
        List<Map<String, Object>> failureLogs = operationLogs(deptA, OP_DELETE);
        assertThat(failureLogs).hasSize(1); assertThat(failureLogs.get(0).get("result_status")).isEqualTo(RESULT_FAILURE);
        assertThat(String.valueOf(failureLogs.get(0).get("failure_reason"))).contains("存在下级部门");
    }
    @Test
    @Tag("AC-DEPT-01-07")
    void deleteDeptWithUsersRejected() {
        String token = loginAs("admin_delete_users", PERMISSION_CREATE, PERMISSION_DELETE, PERMISSION_LIST);
        long deptD = createDeptAndGetId(token, ROOT_DEPT_ID, "部门D", 1, "IDEM-DEL-U-001");
        DeptDeleteReferenceTestSupport.seedUserRow(jdbcTemplate, "user_dept_d", deptD, 1, false);
        HttpResult result = deleteDept(token, String.valueOf(deptD), "0", "IDEM-DEL-U-002");
        assertApiError(result, 409, 150007, "存在关联用户，不可删除");
        JsonNode tree = getDepts(token).body().path("data").path("depts");
        assertThat(findNode(tree, String.valueOf(deptD))).isNotNull();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT is_deleted FROM dept_node WHERE id = ?", Integer.class, deptD)).isZero();
        DeptDeleteReferenceTestSupport.assertFailureAudit(
                operationLogs(deptD, OP_DELETE), deptD, "部门D", "admin_delete_users", "存在关联用户");
    }

    @Test
    @Tag("AC-DEPT-01-07")
    void deleteDeptUsedByDataScopeRejected() {
        String token = loginAs("admin_delete_scope_ref", PERMISSION_CREATE, PERMISSION_DELETE, PERMISSION_LIST);
        long deptE = createDeptAndGetId(token, ROOT_DEPT_ID, "部门E", 1, "IDEM-DEL-R-001");
        long roleId = DeptDeleteReferenceTestSupport.seedCustomRole(jdbcTemplate, "ROLE_DEPT_SCOPE_ACTIVE", 1);
        DeptDeleteReferenceTestSupport.seedRoleDataScope(jdbcTemplate, roleId, deptE, false);
        HttpResult result = deleteDept(token, String.valueOf(deptE), "0", "IDEM-DEL-R-002");
        assertApiError(result, 409, 150008, "被角色数据范围引用，不可删除");
        JsonNode tree = getDepts(token).body().path("data").path("depts");
        assertThat(findNode(tree, String.valueOf(deptE))).isNotNull();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT is_deleted FROM dept_node WHERE id = ?", Integer.class, deptE)).isZero();
        DeptDeleteReferenceTestSupport.assertFailureAudit(
                operationLogs(deptE, OP_DELETE), deptE, "部门E", "admin_delete_scope_ref", "被角色数据范围引用");
    }

    @Test
    @Tag("AC-DEPT-01-08")
    void deleteUnusedDeptSucceedsAndAudits() {
        String token = loginAs("admin_delete", PERMISSION_CREATE, PERMISSION_LIST, PERMISSION_DELETE);
        long deptId = createDeptAndGetId(token, ROOT_DEPT_ID, "部门A", 1, "IDEM-DEL-001");
        HttpResult result = deleteDept(token, String.valueOf(deptId), "0", "IDEM-DEL-002");
        assertThat(result.status()).isEqualTo(200); assertThat(result.body().path("code").asInt()).isZero();
        assertThat(result.body().path("message").asText()).isEqualTo("success"); assertThat(result.body().path("data").isNull()).isTrue();
        assertThat(findNode(getDepts(token).body().path("data").path("depts"), String.valueOf(deptId))).isNull();
        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT is_deleted, delete_token, version FROM dept_node WHERE id = ?", deptId);
        assertThat(((Number) row.get("is_deleted")).intValue()).isEqualTo(1); assertThat(((Number) row.get("delete_token")).longValue()).isEqualTo(deptId);
        assertThat(((Number) row.get("version")).intValue()).isEqualTo(1);
        List<Map<String, Object>> logs = operationLogs(deptId, OP_DELETE);
        assertThat(logs).hasSize(1); assertThat(logs.get(0).get("result_status")).isEqualTo(RESULT_SUCCESS);
        assertThat(logs.get(0).get("module_type")).isEqualTo(MODULE_DEPT); assertThat(logs.get(0).get("target_type")).isEqualTo(TARGET_DEPT);
        assertThat(String.valueOf(logs.get(0).get("target_name"))).isEqualTo("部门A");
        assertThat(String.valueOf(logs.get(0).get("change_before"))).contains("部门A");
    }
    @Test
    @Tag("AC-DEPT-01-09")
    void deleteRootDeptRejected() {
        String token = loginAs("admin_delete_root", PERMISSION_DELETE, PERMISSION_LIST);
        HttpResult result = deleteDept(token, ROOT_DEPT_ID, "0", "IDEM-DEL-R-001");
        assertApiError(result, 409, 150004, "根部门不可删除");
        assertThat(findNode(getDepts(token).body().path("data").path("depts"), ROOT_DEPT_ID)).isNotNull();
        Map<String, Object> rootRow = jdbcTemplate.queryForMap(
                "SELECT is_deleted, is_root, version FROM dept_node WHERE id = 1");
        assertThat(((Number) rootRow.get("is_deleted")).intValue()).isZero(); assertThat(((Number) rootRow.get("is_root")).intValue()).isEqualTo(1);
        assertThat(((Number) rootRow.get("version")).intValue()).isZero();
        List<Map<String, Object>> failureLogs = operationLogs(1L, OP_DELETE);
        assertThat(failureLogs).hasSize(1); assertThat(failureLogs.get(0).get("result_status")).isEqualTo(RESULT_FAILURE);
        assertThat(String.valueOf(failureLogs.get(0).get("failure_reason"))).contains("根部门不可删除");
    }
    @Test
    @Tag("AC-DEPT-01-10")
    void moveRootDeptRejected() {
        String token = loginAs("admin_move_root", PERMISSION_CREATE, PERMISSION_UPDATE, PERMISSION_LIST);
        long deptA = createDeptAndGetId(token, ROOT_DEPT_ID, "部门A", 1, "IDEM-MOVE-R-001");
        HttpResult result = updateDept(
                token, ROOT_DEPT_ID, String.valueOf(deptA), "根部门", 1, "", 0, "IDEM-MOVE-R-002");
        assertApiError(result, 409, 150005, "根部门不可调整上级");
        JsonNode root = getDepts(token).body().path("data").path("depts").get(0);
        assertThat(root.path("parentId").asText()).isEqualTo("0"); assertThat(root.path("isRoot").asBoolean()).isTrue();
        assertThat(root.path("version").asInt()).isZero();
    }
    @Test
    @Tag("AC-DEPT-01-11")
    void deptCreateAndDeleteForbiddenWithoutPermission() {
        String adminToken = loginAs("admin_forbid_setup", PERMISSION_CREATE);
        long deptId = createDeptAndGetId(adminToken, ROOT_DEPT_ID, "部门A", 1, "IDEM-FORBID-001");
        String lisiToken = loginAs("lisi_forbid");
        HttpResult createResult = createDept(lisiToken, ROOT_DEPT_ID, "越权部门", 1, "", "IDEM-FORBID-002");
        HttpResult deleteResult = deleteDept(lisiToken, String.valueOf(deptId), "0", "IDEM-FORBID-003");
        assertApiError(createResult, 403, 100003, "无操作权限");
        assertApiError(deleteResult, 403, 100003, "无操作权限");
        assertThat(activeDeptCount()).isEqualTo(2);
        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT dept_name, version, is_deleted FROM dept_node WHERE id = ?", deptId);
        assertThat(String.valueOf(row.get("dept_name"))).isEqualTo("部门A"); assertThat(((Number) row.get("version")).intValue()).isZero();
        assertThat(((Number) row.get("is_deleted")).intValue()).isZero();
    }
    @Test
    @Tag("AC-DEPT-01-12")
    void moveDeptToAnotherParentSucceedsAndAudits() {
        String token = loginAs("admin_move", PERMISSION_CREATE, PERMISSION_UPDATE, PERMISSION_LIST);
        long deptA = createDeptAndGetId(token, ROOT_DEPT_ID, "部门A", 1, "IDEM-MOVE-001");
        long deptC = createDeptAndGetId(token, ROOT_DEPT_ID, "部门C", 2, "IDEM-MOVE-002");
        HttpResult result = updateDept(
                token, String.valueOf(deptA), String.valueOf(deptC), "部门A", 1, "", 0, "IDEM-MOVE-003");
        assertThat(result.status()).isEqualTo(200); assertThat(result.body().path("code").asInt()).isZero();
        assertThat(result.body().path("data").path("deptId").asText()).isEqualTo(String.valueOf(deptA));
        assertThat(result.body().path("data").path("version").asInt()).isEqualTo(1);
        JsonNode root = getDepts(token).body().path("data").path("depts").get(0);
        assertThat(root.path("children").size()).isEqualTo(1);
        JsonNode nodeC = root.path("children").get(0);
        assertThat(nodeC.path("deptId").asText()).isEqualTo(String.valueOf(deptC)); assertThat(nodeC.path("children").size()).isEqualTo(1);
        JsonNode nodeA = nodeC.path("children").get(0);
        assertThat(nodeA.path("deptId").asText()).isEqualTo(String.valueOf(deptA));
        assertThat(nodeA.path("parentId").asText()).isEqualTo(String.valueOf(deptC));
        List<Map<String, Object>> logs = operationLogs(deptA, OP_UPDATE);
        assertThat(logs).hasSize(1); assertThat(logs.get(0).get("result_status")).isEqualTo(RESULT_SUCCESS);
        assertThat(String.valueOf(logs.get(0).get("change_before")))
                .contains("\"parentId\":\"" + ROOT_DEPT_ID + "\"");
        assertThat(String.valueOf(logs.get(0).get("change_after")))
                .contains("\"parentId\":\"" + deptC + "\"");
    }
    @Test
    @Tag("AC-DEPT-01-13")
    void updateDeptWithMissingParentRejected() {
        String token = loginAs("admin_upd_missing_parent", PERMISSION_CREATE, PERMISSION_UPDATE, PERMISSION_LIST);
        long deptA = createDeptAndGetId(token, ROOT_DEPT_ID, "部门A", 1, "IDEM-UPD-MP-001");
        HttpResult result = updateDept(
                token, String.valueOf(deptA), "999999", "部门A", 1, "", 0, "IDEM-UPD-MP-002");
        assertApiError(result, 400, 150002, "上级部门不存在");
        JsonNode nodeA = findNode(getDepts(token).body().path("data").path("depts"), String.valueOf(deptA));
        assertThat(nodeA.path("parentId").asText()).isEqualTo(ROOT_DEPT_ID); assertThat(nodeA.path("version").asInt()).isZero();
    }
    @Test
    @Tag("AC-DEPT-01-14")
    void sameDisplayOrderDeptsOrderedByCreateTime() {
        String token = loginAs("admin_sort_time", PERMISSION_CREATE, PERMISSION_LIST);
        long deptOld = createDeptAndGetId(token, ROOT_DEPT_ID, "部门旧", 5, "IDEM-SORT-001");
        clock.advance(java.time.Duration.ofMinutes(1));
        long deptNew = createDeptAndGetId(token, ROOT_DEPT_ID, "部门新", 5, "IDEM-SORT-002");
        JsonNode children = getDepts(token).body().path("data").path("depts").get(0).path("children");
        assertThat(children.size()).isEqualTo(2); assertThat(children.get(0).path("deptId").asText()).isEqualTo(String.valueOf(deptOld));
        assertThat(children.get(1).path("deptId").asText()).isEqualTo(String.valueOf(deptNew));
        assertThat(children.get(0).path("displayOrder").asInt()).isEqualTo(5); assertThat(children.get(1).path("displayOrder").asInt()).isEqualTo(5);
    }
    @Test
    @Tag("AC-DEPT-01-04")
    void updateRootDeptNameSucceedsAndKeepsNoParent() {
        String token = loginAs("admin_root_update", PERMISSION_UPDATE, PERMISSION_LIST);
        HttpResult result = updateDept(token, ROOT_DEPT_ID, "0", "集团总部", 1, "根节点备注", 0, "IDEM-ROOT-001");
        assertThat(result.status()).isEqualTo(200); assertThat(result.body().path("code").asInt()).isZero();
        assertThat(result.body().path("data").path("deptId").asText()).isEqualTo(ROOT_DEPT_ID);
        assertThat(result.body().path("data").path("version").asInt()).isEqualTo(1);
        JsonNode root = getDepts(token).body().path("data").path("depts").get(0);
        assertThat(root.path("deptName").asText()).isEqualTo("集团总部"); assertThat(root.path("isRoot").asBoolean()).isTrue();
        assertThat(root.path("parentId").asText()).isEqualTo("0"); assertThat(root.path("remark").asText()).isEqualTo("根节点备注");
        List<Map<String, Object>> logs = operationLogs(1L, OP_UPDATE);
        assertThat(logs).hasSize(1); assertThat(logs.get(0).get("result_status")).isEqualTo(RESULT_SUCCESS);
        assertThat(String.valueOf(logs.get(0).get("change_before"))).contains("根部门");
        assertThat(String.valueOf(logs.get(0).get("change_after"))).contains("集团总部");
    }
    @Test
    @Tag("AC-DEPT-01-02")
    void createDeptSameKeyReplayReturnsFirstResult() {
        String token = loginAs("admin_replay_create", PERMISSION_CREATE);
        String key = "IDEM-DEPT-021";
        HttpResult first = createDept(token, ROOT_DEPT_ID, "部门021", 1, "", key);
        assertThat(first.status()).isEqualTo(200); assertThat(first.body().path("code").asInt()).isZero();
        assertThat(header(first, "Idempotent-Replay")).isNull();
        String deptId = first.body().path("data").path("deptId").asText();
        assertThat(first.body().path("data").path("version").asInt()).isZero();
        HttpResult replay = createDept(token, ROOT_DEPT_ID, "部门021", 1, "", key);
        assertThat(replay.status()).isEqualTo(200); assertThat(replay.body().path("code").asInt()).isZero();
        assertThat(replay.body().path("data").path("deptId").asText()).isEqualTo(deptId);
        assertThat(replay.body().path("data").path("version").asInt()).isZero(); assertThat(header(replay, "Idempotent-Replay")).isEqualTo("true");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM dept_node WHERE parent_id = 1 AND dept_name = '部门021' AND is_deleted = 0",
                Integer.class)).isEqualTo(1);
        assertThat(operationLogs(Long.parseLong(deptId), OP_CREATE)).hasSize(1);
    }
    @Test
    @Tag("AC-DEPT-01-02")
    void createDeptSameKeyDifferentPayloadConflict() {
        String token = loginAs("admin_idem_conflict", PERMISSION_CREATE);
        String key = "IDEM-DEPT-022";
        assertThat(createDept(token, ROOT_DEPT_ID, "部门022A", 1, "", key).status()).isEqualTo(200);
        HttpResult conflict = createDept(token, ROOT_DEPT_ID, "部门022B", 1, "", key);
        assertApiError(conflict, 409, 100006, "幂等键对应的请求参数不一致");
        assertThat(header(conflict, "Idempotent-Replay")).isNull();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM dept_node WHERE dept_name = '部门022A' AND is_deleted = 0", Integer.class))
                .isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM dept_node WHERE dept_name = '部门022B'", Integer.class)).isZero();
    }
    @Test
    @Tag("AC-DEPT-01-02")
    void createDeptCrossUserSameKeyConflict() {
        String tokenAdmin1 = loginAs("admin023a", PERMISSION_CREATE);
        String tokenAdmin2 = loginAs("admin023b", PERMISSION_CREATE);
        String key = "IDEM-DEPT-023";
        assertThat(createDept(tokenAdmin1, ROOT_DEPT_ID, "部门023", 1, "", key).status()).isEqualTo(200);
        HttpResult conflict = createDept(tokenAdmin2, ROOT_DEPT_ID, "部门023B", 1, "", key);
        assertApiError(conflict, 409, 100006, "幂等键对应的请求参数不一致");
        assertThat(conflict.body().path("data").path("deptId").isMissingNode()).isTrue();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM dept_node WHERE dept_name = '部门023' AND is_deleted = 0", Integer.class))
                .isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM dept_node WHERE dept_name = '部门023B'", Integer.class)).isZero();
    }
    @Test
    @Tag("AC-DEPT-01-04")
    void deptWriteStaleVersionConflict() {
        String token = loginAs(
                "admin_stale", PERMISSION_CREATE, PERMISSION_UPDATE, PERMISSION_DELETE, PERMISSION_LIST);
        long deptId = createDeptAndGetId(token, ROOT_DEPT_ID, "部门A", 1, "IDEM-STALE-001");
        for (int index = 0; index < 3; index++) {
            HttpResult update = updateDept(
                    token, String.valueOf(deptId), ROOT_DEPT_ID, "部门A", 1, "", index, "IDEM-STALE-UPD-" + index);
            assertThat(update.status()).isEqualTo(200);
        }
        HttpResult updateResult = updateDept(
                token, String.valueOf(deptId), ROOT_DEPT_ID, "部门A改", 2, "", 2, "IDEM-STALE-002");
        HttpResult deleteResult = deleteDept(token, String.valueOf(deptId), "2", "IDEM-STALE-003");
        assertApiError(updateResult, 409, 100005, "资源状态冲突");
        assertApiError(deleteResult, 409, 100005, "资源状态冲突");
        JsonNode nodeA = findNode(getDepts(token).body().path("data").path("depts"), String.valueOf(deptId));
        assertThat(nodeA).isNotNull(); assertThat(nodeA.path("deptName").asText()).isEqualTo("部门A");
        assertThat(nodeA.path("displayOrder").asInt()).isEqualTo(1); assertThat(nodeA.path("version").asInt()).isEqualTo(3);
    }
    @Test
    @Tag("AC-DEPT-01-02")
    void createDeptMissingIdempotencyKeyRejected() {
        String token = loginAs("admin_no_idem", PERMISSION_CREATE);
        HttpResult result = createDept(token, ROOT_DEPT_ID, "部门025", 1, "", null);
        assertApiError(result, 400, 100001, "请求参数不合法");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM dept_node WHERE dept_name = '部门025'", Integer.class)).isZero();
    }
    @Test
    @Tag("AC-DEPT-01-02")
    void deptWriteEndpointsIdempotencyMatrix() {
        String admin1 = loginAs("admin026a", PERMISSION_CREATE, PERMISSION_UPDATE, PERMISSION_DELETE, PERMISSION_LIST);
        String admin2 = loginAs("admin026b", PERMISSION_CREATE, PERMISSION_UPDATE, PERMISSION_DELETE, PERMISSION_LIST);
        assertCreateIdempotencyMatrix(admin1, admin2);
        assertUpdateIdempotencyMatrix(admin1, admin2);
        assertDeleteIdempotencyMatrix(admin1, admin2);
    }
    private void assertCreateIdempotencyMatrix(String admin1, String admin2) {
        String createKey = "IDEM-DEPT-026-CREATE";
        HttpResult createFirst = createDept(admin1, ROOT_DEPT_ID, "部门026", 1, "", createKey);
        assertThat(createFirst.status()).isEqualTo(200);
        String createdId = createFirst.body().path("data").path("deptId").asText();
        HttpResult createReplay = createDept(admin1, ROOT_DEPT_ID, "部门026", 1, "", createKey);
        assertThat(createReplay.status()).isEqualTo(createFirst.status());
        assertThat(createReplay.body().path("data")).isEqualTo(createFirst.body().path("data"));
        assertThat(header(createReplay, "Idempotent-Replay")).isEqualTo("true");
        assertApiError(createDept(admin1, ROOT_DEPT_ID, "部门026改", 1, "", createKey),
                409, 100006, "幂等键对应的请求参数不一致");
        assertApiError(createDept(admin2, ROOT_DEPT_ID, "部门026", 1, "", createKey),
                409, 100006, "幂等键对应的请求参数不一致");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM dept_node WHERE dept_name IN ('部门026', '部门026改') AND is_deleted = 0",
                Integer.class)).isEqualTo(1);
        assertThat(operationLogs(Long.parseLong(createdId), OP_CREATE).stream()
                .filter(row -> Integer.valueOf(RESULT_SUCCESS).equals(row.get("result_status"))).count())
                .isEqualTo(1);
    }
    private void assertUpdateIdempotencyMatrix(String admin1, String admin2) {
        String updateKey = "IDEM-DEPT-026-UPDATE";
        long updateDeptId = createDeptAndGetId(admin1, ROOT_DEPT_ID, "部门026U", 1, "IDEM-DEPT-026-USETUP");
        HttpResult updateFirst = updateDept(
                admin1, String.valueOf(updateDeptId), ROOT_DEPT_ID, "部门026U改", 2, "", 0, updateKey);
        assertThat(updateFirst.status()).isEqualTo(200);
        HttpResult updateReplay = updateDept(
                admin1, String.valueOf(updateDeptId), ROOT_DEPT_ID, "部门026U改", 2, "", 0, updateKey);
        assertThat(updateReplay.status()).isEqualTo(updateFirst.status());
        assertThat(updateReplay.body().path("data")).isEqualTo(updateFirst.body().path("data"));
        assertThat(header(updateReplay, "Idempotent-Replay")).isEqualTo("true");
        assertApiError(updateDept(
                admin1, String.valueOf(updateDeptId), ROOT_DEPT_ID, "部门026U改", 3, "", 0, updateKey),
                409, 100006, "幂等键对应的请求参数不一致");
        assertApiError(updateDept(
                admin2, String.valueOf(updateDeptId), ROOT_DEPT_ID, "部门026U改", 2, "", 0, updateKey),
                409, 100006, "幂等键对应的请求参数不一致");
        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT dept_name, display_order, version FROM dept_node WHERE id = ?", updateDeptId);
        assertThat(String.valueOf(row.get("dept_name"))).isEqualTo("部门026U改"); assertThat(((Number) row.get("display_order")).intValue()).isEqualTo(2);
        assertThat(((Number) row.get("version")).intValue()).isEqualTo(1);
        assertThat(operationLogs(updateDeptId, OP_UPDATE).stream()
                .filter(item -> Integer.valueOf(RESULT_SUCCESS).equals(item.get("result_status"))).count())
                .isEqualTo(1);
    }
    private void assertDeleteIdempotencyMatrix(String admin1, String admin2) {
        String deleteKey = "IDEM-DEPT-026-DELETE";
        long deleteDeptId = createDeptAndGetId(admin1, ROOT_DEPT_ID, "部门026D", 1, "IDEM-DEPT-026-DSETUP");
        HttpResult deleteFirst = deleteDept(admin1, String.valueOf(deleteDeptId), "0", deleteKey);
        assertThat(deleteFirst.status()).isEqualTo(200); assertThat(deleteFirst.body().path("data").isNull()).isTrue();
        HttpResult deleteReplay = deleteDept(admin1, String.valueOf(deleteDeptId), "0", deleteKey);
        assertThat(deleteReplay.status()).isEqualTo(deleteFirst.status()); assertThat(deleteReplay.body().path("code").asInt()).isZero();
        assertThat(deleteReplay.body().path("data").isNull()).isTrue(); assertThat(header(deleteReplay, "Idempotent-Replay")).isEqualTo("true");
        assertApiError(deleteDept(admin1, String.valueOf(deleteDeptId), "1", deleteKey),
                409, 100006, "幂等键对应的请求参数不一致");
        assertApiError(deleteDept(admin2, String.valueOf(deleteDeptId), "0", deleteKey),
                409, 100006, "幂等键对应的请求参数不一致");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM dept_node WHERE id = ? AND is_deleted = 1", Integer.class, deleteDeptId))
                .isEqualTo(1);
        assertThat(operationLogs(deleteDeptId, OP_DELETE).stream()
                .filter(item -> Integer.valueOf(RESULT_SUCCESS).equals(item.get("result_status"))).count())
                .isEqualTo(1);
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
