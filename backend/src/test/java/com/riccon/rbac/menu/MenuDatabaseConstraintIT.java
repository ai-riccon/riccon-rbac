package com.riccon.rbac.menu;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

/**
 * menu_node 数据库约束与逻辑删除唯一键集成测试：权限标识全局唯一（含停用节点）、同级名称唯一、
 * 目录 NULL 权限标识允许多条、逻辑删除释放 delete_token 业务键与基线索引存在。
 */
class MenuDatabaseConstraintIT extends AbstractMenuIntegrationTest {

    @Test
    @Tag("AC-MENU-01-04")
    @Tag("AC-MENU-01-13")
    void uniqueIndexRejectsDuplicateActivePermissionCodeIncludingDisabled() {
        LocalDateTime now = nowLocal();
        insertMenuRow(0L, "启用菜单", 2, "sys:dup:code", 1, 1, now);
        LocalDateTime later = now.plusMinutes(1);

        assertThatThrownBy(() -> insertMenuRow(0L, "停用菜单", 2, "sys:dup:code", 2, 2, later))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM menu_node WHERE permission_code = 'sys:dup:code' AND is_deleted = 0",
                Integer.class)).isEqualTo(1);
    }

    @Test
    @Tag("AC-MENU-01-04")
    void uniqueIndexRejectsDuplicateActiveSiblingNameAndAllowsNullDirectoryCodes() {
        LocalDateTime now = nowLocal();
        insertMenuRow(0L, "同名节点", 2, "sys:name:one", 1, 1, now);
        insertMenuRow(0L, "目录一", 1, null, 2, 1, now);
        insertMenuRow(0L, "目录二", 1, null, 3, 1, now);

        assertThatThrownBy(() -> insertMenuRow(0L, "同名节点", 2, "sys:name:two", 4, 1, now))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM menu_node WHERE menu_type = 1 AND permission_code IS NULL AND is_deleted = 0",
                Integer.class)).isEqualTo(2);
    }

    @Test
    @Tag("AC-MENU-01-09")
    void logicalDeleteReleasesUniqueKeysForRecreation() {
        LocalDateTime now = nowLocal();
        long firstId = insertMenuRow(0L, "可重建菜单", 2, "sys:recreate:menu", 1, 1, now);
        jdbcTemplate.update(
                "UPDATE menu_node SET is_deleted = 1, delete_token = id, version = version + 1 WHERE id = ?",
                firstId);

        long secondId = insertMenuRow(0L, "可重建菜单", 2, "sys:recreate:menu", 2, 1, now.plusMinutes(1));

        assertThat(secondId).isNotEqualTo(firstId);
        Map<String, Object> firstRow = jdbcTemplate.queryForMap(
                "SELECT is_deleted, delete_token FROM menu_node WHERE id = ?", firstId);
        assertThat(((Number) firstRow.get("is_deleted")).intValue()).isEqualTo(1);
        assertThat(((Number) firstRow.get("delete_token")).longValue()).isEqualTo(firstId);
        Map<String, Object> secondRow = jdbcTemplate.queryForMap(
                "SELECT is_deleted, delete_token FROM menu_node WHERE id = ?", secondId);
        assertThat(((Number) secondRow.get("is_deleted")).intValue()).isZero();
        assertThat(((Number) secondRow.get("delete_token")).longValue()).isZero();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM menu_node WHERE parent_id = 0 AND menu_name = '可重建菜单'", Integer.class))
                .isEqualTo(2);
    }

    @Test
    @Tag("AC-MENU-01-01")
    void menuNodeIndexesMatchBaselineDesign() {
        for (String indexName : new String[] {
                "uk_menu_node_permission_code_delete_token",
                "uk_menu_node_parent_id_menu_name_delete_token",
                "idx_menu_node_parent_id_display_order_create_time_id"
        }) {
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.statistics "
                            + "WHERE table_schema = DATABASE() AND table_name = 'menu_node' AND index_name = ?",
                    Integer.class,
                    indexName);
            assertThat(count).as("索引 %s 应存在", indexName).isPositive();
        }
    }
}
