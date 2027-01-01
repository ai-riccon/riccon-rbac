package com.riccon.rbac.dept;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

/**
 * dept_node 数据库约束与逻辑删除唯一键集成测试：同名未删除唯一、逻辑删除后 delete_token 释放业务键。
 */
class DeptDatabaseConstraintIT extends AbstractDeptIntegrationTest {

    @Test
    @Tag("AC-DEPT-01-03")
    void uniqueIndexRejectsDuplicateActiveSiblingName() {
        LocalDateTime now = nowLocal();
        insertDeptRow(1L, "重复部门", 1, "", false, now);

        assertThatThrownBy(() -> insertDeptRow(1L, "重复部门", 2, "", false, now))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM dept_node WHERE parent_id = 1 AND dept_name = '重复部门'", Integer.class))
                .isEqualTo(1);
    }

    @Test
    @Tag("AC-DEPT-01-08")
    void logicalDeleteReleasesUniqueKeyForSameNameRecreation() {
        LocalDateTime now = nowLocal();
        long firstId = insertDeptRow(1L, "可重建部门", 1, "", false, now);
        jdbcTemplate.update(
                "UPDATE dept_node SET is_deleted = 1, delete_token = id, version = version + 1 WHERE id = ?",
                firstId);

        long secondId = insertDeptRow(1L, "可重建部门", 2, "", false, now.plusMinutes(1));

        assertThat(secondId).isNotEqualTo(firstId);
        Map<String, Object> firstRow = jdbcTemplate.queryForMap(
                "SELECT is_deleted, delete_token FROM dept_node WHERE id = ?", firstId);
        assertThat(((Number) firstRow.get("is_deleted")).intValue()).isEqualTo(1);
        assertThat(((Number) firstRow.get("delete_token")).longValue()).isEqualTo(firstId);
        Map<String, Object> secondRow = jdbcTemplate.queryForMap(
                "SELECT is_deleted, delete_token FROM dept_node WHERE id = ?", secondId);
        assertThat(((Number) secondRow.get("is_deleted")).intValue()).isZero();
        assertThat(((Number) secondRow.get("delete_token")).longValue()).isZero();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM dept_node WHERE parent_id = 1 AND dept_name = '可重建部门'", Integer.class))
                .isEqualTo(2);
    }

    @Test
    @Tag("AC-DEPT-01-01")
    void deptNodeIndexesMatchBaselineDesign() {
        for (String indexName : new String[] {
                "uk_dept_node_parent_id_dept_name_delete_token",
                "idx_dept_node_parent_id_display_order_create_time_id"
        }) {
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.statistics "
                            + "WHERE table_schema = DATABASE() AND table_name = 'dept_node' AND index_name = ?",
                    Integer.class,
                    indexName);
            assertThat(count).as("索引 %s 应存在", indexName).isPositive();
        }
    }
}
