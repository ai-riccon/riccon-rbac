package com.riccon.rbac.dept;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.riccon.rbac.dept.api.DeptQueryApi;
import com.riccon.rbac.dept.api.DeptRootApi;
import com.riccon.rbac.dept.api.DeptRootInfo;

/**
 * IF-DEPT-05 部门查询与 IF-DEPT-06 根部门幂等确保内部公开接口集成测试（TASK-DEPT-01-01 自测补充）。
 */
class DeptInternalApiIT extends AbstractDeptIntegrationTest {

    @Autowired
    private DeptQueryApi deptQueryApi;

    @Autowired
    private DeptRootApi deptRootApi;

    @Test
    @Tag("AC-DEPT-01-01")
    void deptQueryApiReportsExistenceHierarchyAndSubtree() {
        String token = loginAs(
                "admin_internal_query", PERMISSION_CREATE, PERMISSION_DELETE, PERMISSION_LIST);
        long deptA = createDeptAndGetId(token, ROOT_DEPT_ID, "部门A", 1, "IDEM-IQ-001");
        long deptB = createDeptAndGetId(token, String.valueOf(deptA), "部门B", 1, "IDEM-IQ-002");
        long deptC = createDeptAndGetId(token, ROOT_DEPT_ID, "部门C", 2, "IDEM-IQ-003");
        long deptDeleted = createDeptAndGetId(token, ROOT_DEPT_ID, "部门D", 3, "IDEM-IQ-004");
        HttpResult delete = deleteDept(token, String.valueOf(deptDeleted), "0", "IDEM-IQ-005");
        assertThat(delete.status()).isEqualTo(200);

        assertThat(deptQueryApi.existsActive(1L)).isTrue();
        assertThat(deptQueryApi.existsActive(deptA)).isTrue();
        assertThat(deptQueryApi.existsActive(999999L)).isFalse();
        assertThat(deptQueryApi.existsActive(deptDeleted)).isFalse();
        assertThat(deptQueryApi.isSelfOrDescendant(1L, 1L)).isTrue();
        assertThat(deptQueryApi.isSelfOrDescendant(1L, deptB)).isTrue();
        assertThat(deptQueryApi.isSelfOrDescendant(deptA, deptB)).isTrue();
        assertThat(deptQueryApi.isSelfOrDescendant(deptA, deptA)).isTrue();
        assertThat(deptQueryApi.isSelfOrDescendant(deptB, deptA)).isFalse();
        assertThat(deptQueryApi.isSelfOrDescendant(deptA, deptC)).isFalse();
        assertThat(deptQueryApi.isSelfOrDescendant(999999L, deptA)).isFalse();
        assertThat(deptQueryApi.isSelfOrDescendant(1L, deptDeleted)).isFalse();
        assertThat(deptQueryApi.listSelfAndDescendantIds(1L))
                .containsExactlyInAnyOrder(1L, deptA, deptB, deptC);
        assertThat(deptQueryApi.listSelfAndDescendantIds(deptA)).containsExactlyInAnyOrder(deptA, deptB);
        assertThat(deptQueryApi.listSelfAndDescendantIds(deptB)).containsExactly(deptB);
        assertThat(deptQueryApi.listSelfAndDescendantIds(999999L)).isEmpty();
        assertThat(deptQueryApi.listSelfAndDescendantIds(deptDeleted)).isEmpty();
    }

    @Test
    @Tag("AC-DEPT-01-01")
    void ensureRootDepartmentCreatesOnceWhenMissing() {
        jdbcTemplate.update("DELETE FROM dept_node");

        DeptRootInfo first = deptRootApi.ensureRootDepartment("根部门");

        assertThat(first.created()).isTrue();
        assertThat(first.deptName()).isEqualTo("根部门");
        assertThat(first.version()).isZero();
        assertThat(first.deptId()).isPositive();
        MapRow rootRow = jdbcTemplate.queryForObject(
                "SELECT parent_id, is_root, display_order, is_deleted FROM dept_node WHERE id = ?",
                (rs, rowNum) -> new MapRow(
                        rs.getLong("parent_id"), rs.getInt("is_root"), rs.getInt("display_order"),
                        rs.getInt("is_deleted")),
                first.deptId());
        assertThat(rootRow.parentId()).isZero();
        assertThat(rootRow.isRoot()).isEqualTo(1);
        assertThat(rootRow.displayOrder()).isEqualTo(1);
        assertThat(rootRow.isDeleted()).isZero();

        DeptRootInfo second = deptRootApi.ensureRootDepartment("根部门");
        DeptRootInfo differentName = deptRootApi.ensureRootDepartment("另一个根部门");

        assertThat(second.created()).isFalse();
        assertThat(second.deptId()).isEqualTo(first.deptId());
        assertThat(second.deptName()).isEqualTo("根部门");
        assertThat(differentName.created()).isFalse();
        assertThat(differentName.deptId()).isEqualTo(first.deptId());
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM dept_node WHERE is_deleted = 0 AND is_root = 1", Integer.class))
                .isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM dept_node", Integer.class)).isEqualTo(1);
    }

    @Test
    @Tag("AC-DEPT-01-01")
    void ensureRootDepartmentReusesExistingRoot() {
        DeptRootInfo info = deptRootApi.ensureRootDepartment("根部门");

        assertThat(info.created()).isFalse();
        assertThat(info.deptId()).isEqualTo(1L);
        assertThat(info.deptName()).isEqualTo("根部门");
        assertThat(info.version()).isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM dept_node", Integer.class)).isEqualTo(1);
    }

    private record MapRow(long parentId, int isRoot, int displayOrder, int isDeleted) {
    }
}
