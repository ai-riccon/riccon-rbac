package com.riccon.rbac.user;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationContext;

import com.riccon.rbac.platform.AbstractIntegrationTest.HttpResult;
import com.riccon.rbac.user.application.SystemInitializationRunner;

/**
 * 用户模块内部边界集成测试：>1,000 部门数据范围分批、编辑判定顺序与脱敏姓名提交保护。
 */
class UserInternalApiIT extends AbstractUserIntegrationTest {

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    @Tag("AC-USER-01-18")
    void deptScopeOverThousandDepartmentsUsesBatchedQueryAndApplicationFilter() {
        List<Object[]> deptRows = new ArrayList<>();
        for (int id = 1001; id <= 2000; id++) {
            deptRows.add(new Object[] {id, "批量部门" + id});
        }
        jdbcTemplate.batchUpdate(
                "INSERT INTO dept_node (id, parent_id, dept_name, display_order, is_root) VALUES (?, 1, ?, 1, 0)",
                deptRows);
        jdbcTemplate.update(
                "INSERT INTO dept_node (id, parent_id, dept_name, display_order, is_root) VALUES (3000, 1, '范围外部门', 1, 0)");
        long roleId = seedRoleWithPermissions("ROLE_MANY_1001", 5, PERM_LIST);
        List<Long> deptIds = new ArrayList<>();
        deptIds.add(1L);
        for (long id = 1001L; id <= 2000L; id++) {
            deptIds.add(id);
        }
        List<Object[]> scopeRows = new ArrayList<>();
        for (Long deptId : deptIds) {
            scopeRows.add(new Object[] {roleId, deptId});
        }
        jdbcTemplate.batchUpdate("INSERT INTO role_data_scope_dept (role_id, dept_id) VALUES (?, ?)", scopeRows);
        long adminId = seedUserWithDept("admin_many_depts", "多部门管理员", 1, PWD_VALID_8, 1L, false);
        bindUserRole(adminId, roleId);
        long visibleId = seedUserWithDept("visible_target", "范围内用户", 1, PWD_VALID_8, 1999L, false);
        long hiddenId = seedUserWithDept("hidden_target", "范围外用户", 1, PWD_VALID_8, 3000L, false);
        String token = loginToken("admin_many_depts", PWD_VALID_8);

        HttpResult all = getUsers(token, "pageSize=200");
        assertThat(all.status()).as(all.rawBody()).isEqualTo(200);
        List<String> ids = new ArrayList<>();
        for (var node : all.body().path("data").path("list")) {
            ids.add(node.path("userId").asText());
        }
        assertThat(ids).contains(String.valueOf(visibleId)).doesNotContain(String.valueOf(hiddenId));
        assertThat(all.body().path("data").path("total").asInt())
                .isEqualTo(all.body().path("data").path("list").size());

        HttpResult contains = getUsers(token, "loginAccount=visible_&pageSize=20");
        assertThat(contains.status()).as(contains.rawBody()).isEqualTo(200);
        assertThat(contains.body().path("data").path("total").asInt()).isEqualTo(1);
        assertThat(contains.body().path("data").path("list").get(0).path("userId").asText())
                .isEqualTo(String.valueOf(visibleId));
    }

    @Test
    @Tag("AC-USER-01-18")
    void updateUserPermissionOrderAndMaskedRealNamePreservation() {
        long roleId = seedRole("ROLE_UPDATE_ORDER", 1, 1);
        long target = seedUserSimple("zhangsan", "张三", 1, PWD_VALID_8);
        bindUserRole(target, roleId);
        String updateOnly = loginAsAdmin("update_only_admin", 1L, 1, false, PERM_UPDATE);
        Map<String, Object> body = updateBody("张三", "1", List.of(String.valueOf(roleId)), "DISABLED", 0);
        assertError(updateUser(updateOnly, 999999L, body, "IDEM-ORDER-001"), 403, 100003, "无操作权限");
        assertError(updateUser(updateOnly, target, body, "IDEM-ORDER-001B"), 403, 100003, "无操作权限");

        String both = loginAsAdmin("update_status_admin", 1L, 1, false, PERM_UPDATE, PERM_STATUS);
        assertError(updateUser(both, 999999L, body, "IDEM-ORDER-001C"), 404, 100004, "资源不存在");
        Map<String, Object> maskedBody = updateBody("张*", "1", List.of(String.valueOf(roleId)), "ENABLED", 0);
        HttpResult preserved = updateUser(both, target, maskedBody, "IDEM-ORDER-002");
        assertThat(preserved.status()).as(preserved.rawBody()).isEqualTo(200);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT real_name FROM user_account WHERE id = ?", String.class, target)).isEqualTo("张三");
        Map<String, Object> log = singleOperationLog(target, 2, 1);
        assertThat(String.valueOf(log.get("change_after"))).contains("张三");
    }

    @Test
    void controlledInitializationRunnerIsDisabledByDefaultAndGuardedByProperty() {
        assertThat(applicationContext.getBeansOfType(SystemInitializationRunner.class)).isEmpty();
        ConditionalOnProperty condition = SystemInitializationRunner.class
                .getAnnotation(ConditionalOnProperty.class);
        assertThat(condition).isNotNull();
        assertThat(condition.name()).containsExactly("riccon.user.system-initialization.enabled");
        assertThat(condition.havingValue()).isEqualTo("true");
    }
}
