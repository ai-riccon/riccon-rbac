package com.riccon.rbac.dept;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;

/**
 * 部门删除引用约束测试夹具：构造真实 user_account/role_info/role_data_scope_dept 数据并校验失败审计字段。
 */
final class DeptDeleteReferenceTestSupport {

    private static final int MODULE_DEPT = 5;
    private static final int OP_DELETE = 3;
    private static final int TARGET_DEPT = 4;
    private static final int RESULT_FAILURE = 2;

    private DeptDeleteReferenceTestSupport() {
    }

    /**
     * 写入指定归属部门的用户行；deleted=true 时模拟逻辑删除并写 delete_token=id。
     */
    static long seedUserRow(
            JdbcTemplate jdbcTemplate, String loginAccount, long deptId, int enableStatus, boolean deleted) {
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO user_account (login_account, real_name, dept_id, enable_status, is_initial_admin, "
                            + "is_deleted, delete_token) VALUES (?, ?, ?, ?, 0, ?, 0)",
                    Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, loginAccount);
            statement.setString(2, loginAccount + "_NAME");
            statement.setLong(3, deptId);
            statement.setInt(4, enableStatus);
            statement.setInt(5, deleted ? 1 : 0);
            return statement;
        }, keyHolder);
        long userId = keyHolder.getKey().longValue();
        if (deleted) {
            jdbcTemplate.update(
                    "UPDATE user_account SET login_account = '', real_name = '', delete_token = id WHERE id = ?",
                    userId);
        }
        return userId;
    }

    /**
     * 写入 CUSTOM 数据范围角色（data_scope_type=5）。
     */
    static long seedCustomRole(JdbcTemplate jdbcTemplate, String roleCode, int enableStatus) {
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO role_info (role_name, role_code, enable_status, data_scope_type, remark, is_builtin) "
                            + "VALUES (?, ?, ?, 5, '', 0)",
                    Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, roleCode + "_NAME");
            statement.setString(2, roleCode);
            statement.setInt(3, enableStatus);
            return statement;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    /**
     * 写入角色自定义数据范围部门引用；deleted=true 时模拟逻辑删除并写 delete_token=id。
     */
    static void seedRoleDataScope(JdbcTemplate jdbcTemplate, long roleId, long deptId, boolean deleted) {
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO role_data_scope_dept (role_id, dept_id, version, is_deleted, delete_token) "
                            + "VALUES (?, ?, 0, ?, 0)",
                    Statement.RETURN_GENERATED_KEYS);
            statement.setLong(1, roleId);
            statement.setLong(2, deptId);
            statement.setInt(3, deleted ? 1 : 0);
            return statement;
        }, keyHolder);
        long linkId = keyHolder.getKey().longValue();
        if (deleted) {
            jdbcTemplate.update("UPDATE role_data_scope_dept SET delete_token = id WHERE id = ?", linkId);
        }
    }

    /**
     * 断言指定部门删除失败审计恰有一条且关键字段完整。
     */
    static void assertFailureAudit(
            List<Map<String, Object>> logs, long targetId, String targetName, String operatorAccount, String reasonPart) {
        List<Map<String, Object>> failureLogs = logs.stream()
                .filter(row -> Integer.valueOf(RESULT_FAILURE).equals(row.get("result_status")))
                .toList();
        assertThat(failureLogs).hasSize(1);
        Map<String, Object> log = failureLogs.get(0);
        assertThat(log.get("module_type")).isEqualTo(MODULE_DEPT);
        assertThat(log.get("operation_type")).isEqualTo(OP_DELETE);
        assertThat(log.get("target_type")).isEqualTo(TARGET_DEPT);
        assertThat(String.valueOf(log.get("target_id"))).isEqualTo(String.valueOf(targetId));
        assertThat(String.valueOf(log.get("target_name"))).isEqualTo(targetName);
        assertThat(log.get("operator_id")).isNotNull();
        assertThat(String.valueOf(log.get("operator_account"))).isEqualTo(operatorAccount);
        assertThat(String.valueOf(log.get("source_ip"))).isNotBlank();
        assertThat(String.valueOf(log.get("failure_reason"))).contains(reasonPart);
    }
}
