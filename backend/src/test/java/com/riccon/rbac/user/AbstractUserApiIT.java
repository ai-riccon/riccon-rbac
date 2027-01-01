package com.riccon.rbac.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.reset;

import java.util.List;
import java.util.Map;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import com.riccon.rbac.audit.application.writer.AuditWriterImpl;
import com.riccon.rbac.auth.infra.AuthCredentialAdminMapper;
import com.riccon.rbac.platform.AbstractIntegrationTest.HttpResult;
import com.riccon.rbac.user.api.SystemInitCommand;
import com.riccon.rbac.user.api.SystemInitializationApi;

/**
 * 用户管理接口集成测试公共用例：TC-USER-01-001 至 023，按测试标识由 UserApiIT 继承执行。
 */
abstract class AbstractUserApiIT extends AbstractUserIntegrationTest {

    @MockitoSpyBean
    AuditWriterImpl auditWriterSpy;

    @MockitoSpyBean
    AuthCredentialAdminMapper authCredentialAdminMapperSpy;

    @Autowired
    SystemInitializationApi systemInitializationApi;

    @Autowired
    Flyway flyway;

    @BeforeEach
    void resetSpies() {
        reset(auditWriterSpy);
        reset(authCredentialAdminMapperSpy);
    }

    @Test
    @Tag("AC-USER-01-01")
    void listUsersReturnsMaskedPagedUsersWithoutPassword() {
        seedUserSimple("zhangsan", "张三", 1, PWD_VALID_8);
        String admin = loginAsAdmin("admin_list_001", 1L, 1, false, PERM_LIST);
        HttpResult result = getUsers(admin, "pageNum=1&pageSize=20");
        assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().path("code").asInt()).isZero();
        assertThat(result.body().path("data").path("total").asInt()).isGreaterThanOrEqualTo(2);
        assertThat(result.body().path("data").path("list").isArray()).isTrue();
        assertThat(result.rawBody())
                .doesNotContain("password", "passwordHash", "salt", "zhangsan", "张三");
        var item = findByLoginMask(result.body().path("data").path("list"), "z***n");
        assertThat(item).isNotNull();
        assertThat(item.path("realName").asText()).isEqualTo("张*");
        assertThat(item.path("deptName").asText()).isEqualTo("根部门");
        assertThat(item.has("password")).isFalse();
        assertThat(item.has("userId")).isTrue();
        assertThat(item.has("version")).isTrue();
    }

    @Test
    @Tag("AC-USER-01-02")
    void deptFilterIncludesDescendantsAndStatusFilterIsExact() {
        long c1 = insertDept(1L, "子部门一", 1);
        long c2 = insertDept(1L, "子部门二", 2);
        long u1 = seedUserSimple("u_001_01", "用户一", 1, PWD_VALID_8);
        long u2 = seedUserWithDept("u_001_02", "用户二", 1, PWD_VALID_8, c1, false);
        long u3 = seedUserWithDept("u_001_03", "用户三", 2, PWD_VALID_8, c2, false);
        String admin = loginAsAdmin("admin_list_002", 1L, 1, false, PERM_LIST);
        HttpResult dept = getUsers(admin, "deptId=1&pageSize=200");
        assertThat(dept.status()).isEqualTo(200);
        List<Long> ids = userIds(dept.body().path("data").path("list"));
        assertThat(ids).contains(u1, u2, u3);
        HttpResult disabled = getUsers(admin, "enableStatus=DISABLED&pageSize=200");
        assertThat(disabled.status()).isEqualTo(200);
        List<Long> disabledIds = userIds(disabled.body().path("data").path("list"));
        assertThat(disabledIds).containsOnly(u3);
        assertThat(disabled.body().path("data").path("list").get(0).path("enableStatus").asText())
                .isEqualTo("DISABLED");
    }

    @Test
    @Tag("AC-USER-01-03")
    void createUserSucceedsEnabledAndAuditsWithoutPassword() {
        long roleId = seedRole("ROLE_CREATE_003", 1, 1);
        String admin = loginAsAdmin("admin_create_003", 1L, 1, false, PERM_CREATE, PERM_LIST);
        HttpResult created = createUser(admin, createUserBody(
                "test_user_003", "测试用户甲", "1", List.of(String.valueOf(roleId)), PWD_VALID_8),
                "IDEM-CREATE-003");
        assertThat(created.status()).as(created.rawBody()).isEqualTo(200);
        assertThat(created.body().path("code").asInt()).isZero();
        long userId = created.body().path("data").path("userId").asLong();
        assertThat(userId).isPositive();
        assertThat(created.body().path("data").path("version").asInt()).isZero();
        HttpResult list = getUsers(admin, "loginAccount=test_user_003");
        assertThat(list.status()).isEqualTo(200);
        var item = findByUserId(list.body().path("data").path("list"), userId);
        assertThat(item).isNotNull();
        assertThat(item.path("loginAccount").asText()).isEqualTo("t***3");
        assertThat(item.path("realName").asText()).isEqualTo("测****");
        assertThat(item.path("deptId").asText()).isEqualTo("1");
        assertThat(item.path("enableStatus").asText()).isEqualTo("ENABLED");
        assertThat(item.path("roles").toString()).contains(String.valueOf(roleId));
        assertThat(countOperationLogs(1, userId, 1)).isEqualTo(1);
        Map<String, Object> log = singleOperationLog(userId, 1, 1);
        assertThat(log.get("result_status").toString()).isEqualTo("1");
        String after = String.valueOf(log.get("change_after"));
        assertThat(after).contains("测试用户甲").contains("test_user_003").contains("1")
                .contains(String.valueOf(roleId)).doesNotContain("Abcd1234").doesNotContain("password");
    }

    @Test
    @Tag("AC-USER-01-04")
    void createUserDuplicateLoginAccountRejected() {
        seedUserSimple("zhangsan", "张三", 1, PWD_VALID_8);
        String admin = loginAsAdmin("admin_create_004", 1L, 1, false, PERM_CREATE);
        int before = activeUserCount();
        HttpResult result = createUser(admin, createUserBody(
                "zhangsan", "张三", "1", List.of(), PWD_VALID_8), "IDEM-CREATE-004");
        assertError(result, 409, 120001, "登录账号已存在");
        assertThat(activeUserCount()).isEqualTo(before);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_account WHERE login_account = 'zhangsan' AND is_deleted = 0",
                Integer.class)).isEqualTo(1);
    }

    @Test
    @Tag("AC-USER-01-05")
    void createUserWeakInitialPasswordRejected() {
        String admin = loginAsAdmin("admin_create_005", 1L, 1, false, PERM_CREATE);
        HttpResult result = createUser(admin, createUserBody(
                "test_user_005", "测试五", "1", List.of(), "abcdefgh"), "IDEM-CREATE-005");
        assertError(result, 400, 110010, "密码字符类别数量不足");
        assertThat(activeUserCount()).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM auth_credential", Integer.class)).isEqualTo(1);
    }

    @Test
    @Tag("AC-USER-01-06")
    void createUserWithoutDepartmentRejected() {
        String admin = loginAsAdmin("admin_create_006", 1L, 1, false, PERM_CREATE);
        HttpResult missing = createUser(admin, createUserBody(
                "test_user_006", "测试六", null, List.of(), PWD_VALID_8), "IDEM-CREATE-006A");
        assertError(missing, 400, 120006, "归属部门必填");
        Map<String, Object> body = createUserBody("test_user_006", "测试六", null, List.of(), PWD_VALID_8);
        body.put("deptId", null);
        HttpResult nullDept = createUser(admin, body, "IDEM-CREATE-006B");
        assertError(nullDept, 400, 120006, "归属部门必填");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_account WHERE login_account = 'test_user_006'", Integer.class))
                .isZero();
    }

    @Test
    @Tag("AC-USER-01-07")
    void createUserWithDisabledRoleRejected() {
        long disabledRole = seedRole("ROLE_DISABLED_007", 2, 1);
        String admin = loginAsAdmin("admin_create_007", 1L, 1, false, PERM_CREATE);
        HttpResult result = createUser(admin, createUserBody(
                "test_user_007", "测试七", "1", List.of(String.valueOf(disabledRole)), PWD_VALID_8),
                "IDEM-CREATE-007");
        assertError(result, 400, 120008, "角色已停用");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_account WHERE login_account = 'test_user_007'", Integer.class))
                .isZero();
    }

    @Test
    @Tag("AC-USER-01-07")
    void updateUserWithMissingRoleRejected() {
        long roleId = seedRole("ROLE_UPDATE_008", 1, 1);
        long target = seedUserSimple("targetuser008", "目标八", 1, PWD_VALID_8);
        bindUserRole(target, roleId);
        String admin = loginAsAdmin("admin_update_008", 1L, 1, false, PERM_UPDATE, PERM_LIST);
        Map<String, Object> body = updateBody("目标八", "1", List.of("999999"), "ENABLED", 0);
        HttpResult result = updateUser(admin, target, body, "IDEM-UPDATE-008");
        assertError(result, 400, 120009, "角色不存在");
        HttpResult detail = getUsers(admin, null);
        assertThat(detail.status()).isEqualTo(200);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT version FROM user_account WHERE id = ?", Integer.class, target)).isZero();
        assertThat(jdbcTemplate.queryForList(
                "SELECT role_id FROM user_role WHERE user_id = ? AND is_deleted = 0", Long.class, target))
                .containsExactly(roleId);
    }

    @Test
    @Tag("AC-USER-01-08")
    void updateUserSucceedsAndAuditsBeforeAfter() {
        long d2 = insertDept(1L, "部门二", 1);
        long r1 = seedRole("ROLE_UPDATE_009_1", 1, 1);
        long r2 = seedRole("ROLE_UPDATE_009_2", 1, 1);
        long target = seedUserSimple("targetuser009", "张三", 1, PWD_VALID_8);
        bindUserRole(target, r1);
        jdbcTemplate.update("UPDATE user_account SET version = 1 WHERE id = ?", target);
        String admin = loginAsAdmin("admin_update_009", 1L, 1, false, PERM_UPDATE, PERM_STATUS, PERM_LIST);
        Map<String, Object> body = updateBody("李四", String.valueOf(d2),
                List.of(String.valueOf(r2)), "ENABLED", 1);
        HttpResult result = updateUser(admin, target, body, "IDEM-UPDATE-009");
        assertThat(result.status()).as(result.rawBody()).isEqualTo(200);
        assertThat(result.body().path("data").path("version").asInt()).isEqualTo(2);
        HttpResult detail = request("GET", "/v1/users/" + target, null, admin, null);
        assertThat(detail.status()).isEqualTo(200);
        assertThat(detail.body().path("data").path("realName").asText()).isEqualTo("李*");
        assertThat(detail.body().path("data").path("deptId").asText()).isEqualTo(String.valueOf(d2));
        assertThat(detail.body().path("data").path("version").asInt()).isEqualTo(2);
        assertThat(detail.body().path("data").path("roles").toString()).contains(String.valueOf(r2));
        assertThat(countOperationLogs(2, target, 1)).isEqualTo(1);
        Map<String, Object> log = singleOperationLog(target, 2, 1);
        assertThat(String.valueOf(log.get("change_before"))).contains("张三").contains("1")
                .contains(String.valueOf(r1));
        assertThat(String.valueOf(log.get("change_after"))).contains("李四").contains(String.valueOf(d2))
                .contains(String.valueOf(r2));
    }

    @Test
    @Tag("AC-USER-01-09")
    void updateUserLoginAccountImmutableRejected() {
        long target = seedUserSimple("zhangsan", "张三", 1, PWD_VALID_8);
        String admin = loginAsAdmin("admin_update_010", 1L, 1, false, PERM_UPDATE);
        Map<String, Object> body = updateBody("张三", "1", List.of(), "ENABLED", 0);
        body.put("loginAccount", "zhangsan_new");
        HttpResult result = updateUser(admin, target, body, "IDEM-UPDATE-010");
        assertError(result, 400, 120002, "登录账号不可修改");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT version FROM user_account WHERE id = ?", Integer.class, target)).isZero();
    }

    @Test
    @Tag("AC-USER-01-10")
    void disableUserInvalidatesSessionsAndBlocksLogin() {
        long target = seedUserSimple("targetuser011", "目标十一", 1, PWD_VALID_8);
        String token1 = loginToken("targetuser011", PWD_VALID_8);
        String token2 = loginToken("targetuser011", PWD_VALID_8);
        String admin = loginAsAdmin("admin_status_011", 1L, 1, false, PERM_STATUS);
        HttpResult disabled = updateStatus(admin, target, "DISABLED", 0, "IDEM-STATUS-011");
        assertThat(disabled.status()).as(disabled.rawBody()).isEqualTo(200);
        assertThat(disabled.body().path("data").path("enableStatus").asText()).isEqualTo("DISABLED");
        assertThat(disabled.body().path("data").path("version").asInt()).isEqualTo(1);
        assertError(getUsers(token1, null), 401, 100002, "未认证或凭证已过期");
        assertError(request("GET", "/v1/auth/session", null, token2, null), 401, 100002, "未认证或凭证已过期");
        String captchaId = issueCaptchaData().path("captchaId").asText();
        HttpResult loginResult = login("targetuser011", PWD_VALID_8, captchaId, FIXED_CAPTCHA_CODE);
        assertError(loginResult, 401, 110003, "账号已停用");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT version FROM user_account WHERE id = ?", Integer.class, target)).isEqualTo(1);
    }

    @Test
    @Tag("AC-USER-01-11")
    void disableInitialAdminRejected() {
        long adminId = seedUserWithDept("admin_init_012", "初始管理员", 1, PWD_VALID_8, 1L, true);
        String operator = loginAsAdmin("admin_status_012", 1L, 1, false, PERM_STATUS);
        HttpResult result = updateStatus(operator, adminId, "DISABLED", 0, "IDEM-STATUS-012");
        assertError(result, 409, 120003, "初始超级管理员账号不可停用");
        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT enable_status, version FROM user_account WHERE id = ?", adminId);
        assertThat(((Number) row.get("enable_status")).intValue()).isEqualTo(1);
        assertThat(((Number) row.get("version")).intValue()).isZero();
    }

    @Test
    @Tag("AC-USER-01-12")
    void enableDisabledUserAllowsLogin() {
        long target = seedUserSimple("targetuser013", "目标十三", 2, PWD_VALID_8);
        String admin = loginAsAdmin("admin_status_013", 1L, 1, false, PERM_STATUS);
        HttpResult enabled = updateStatus(admin, target, "ENABLED", 0, "IDEM-STATUS-013");
        assertThat(enabled.status()).as(enabled.rawBody()).isEqualTo(200);
        assertThat(enabled.body().path("data").path("enableStatus").asText()).isEqualTo("ENABLED");
        assertThat(enabled.body().path("data").path("version").asInt()).isEqualTo(1);
        String captchaId = issueCaptchaData().path("captchaId").asText();
        HttpResult loginResult = login("targetuser013", PWD_VALID_8, captchaId, FIXED_CAPTCHA_CODE);
        assertThat(loginResult.status()).isEqualTo(200);
        assertThat(loginResult.body().path("data").path("token").asText()).isNotBlank();
        assertThat(loginResult.body().path("data").path("user").path("loginAccount").asText())
                .isEqualTo("t***3");
    }

    @Test
    @Tag("AC-USER-01-13")
    void resetUserPasswordInvalidatesSessionsAndForcesChange() {
        long target = seedUserSimple("targetuser014", "目标十四", 1, PWD_OLD_VALID);
        String token = loginToken("targetuser014", PWD_OLD_VALID);
        String admin = loginAsAdmin("admin_reset_014", 1L, 1, false, PERM_RESET);
        HttpResult result = resetPassword(admin, target, PWD_NEW_VALID, 0, "IDEM-RESET-014");
        assertThat(result.status()).as(result.rawBody()).isEqualTo(200);
        assertThat(result.body().path("data").path("version").asInt()).isEqualTo(1);
        assertError(getUsers(token, null), 401, 100002, "未认证或凭证已过期");
        String captcha1 = issueCaptchaData().path("captchaId").asText();
        assertError(login("targetuser014", PWD_OLD_VALID, captcha1, FIXED_CAPTCHA_CODE),
                401, 110002, "账号或密码错误");
        String captcha2 = issueCaptchaData().path("captchaId").asText();
        HttpResult newLogin = login("targetuser014", PWD_NEW_VALID, captcha2, FIXED_CAPTCHA_CODE);
        assertThat(newLogin.status()).isEqualTo(200);
        assertThat(newLogin.body().path("data").path("passwordChangeRequired").asBoolean()).isTrue();
        String newToken = newLogin.body().path("data").path("token").asText();
        assertThat(getUsers(newToken, null).status()).isEqualTo(403);
        assertThat(countOperationLogs(8, target, 1)).isEqualTo(1);
        Map<String, Object> log = singleOperationLog(target, 8, 1);
        assertThat(String.valueOf(log.get("change_after"))).doesNotContain(PWD_NEW_VALID, PWD_OLD_VALID, "$2a$", "$2b$");
    }

    @Test
    @Tag("AC-USER-01-14")
    void resetUserPasswordWeakValueRejected() {
        long target = seedUserSimple("targetuser015", "目标十五", 1, PWD_OLD_VALID);
        String admin = loginAsAdmin("admin_reset_015", 1L, 1, false, PERM_RESET);
        HttpResult result = resetPassword(admin, target, "abcdefgh", 0, "IDEM-RESET-015");
        assertError(result, 400, 110010, "密码字符类别数量不足");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT version FROM user_account WHERE id = ?", Integer.class, target)).isZero();
        String captchaId = issueCaptchaData().path("captchaId").asText();
        HttpResult oldLogin = login("targetuser015", PWD_OLD_VALID, captchaId, FIXED_CAPTCHA_CODE);
        assertThat(oldLogin.status()).isEqualTo(200);
        assertThat(oldLogin.body().path("data").path("token").asText()).isNotBlank();
    }

    @Test
    @Tag("AC-USER-01-15")
    void deleteUserInvalidatesSessionAndAuditsBeforeValue() {
        long target = seedUserSimple("targetuser016", "目标十六", 1, PWD_VALID_8);
        bindUserRole(target, seedRole("ROLE_DELETE_016", 1, 1));
        String token = loginToken("targetuser016", PWD_VALID_8);
        String admin = loginAsAdmin("admin_delete_016", 1L, 1, false, PERM_DELETE, PERM_LIST);
        HttpResult result = deleteUser(admin, target, 0, "IDEM-DELETE-016");
        assertThat(result.status()).as(result.rawBody()).isEqualTo(200);
        assertThat(result.body().path("code").asInt()).isZero();
        assertThat(result.body().path("data").isNull()).isTrue();
        assertError(getUsers(token, null), 401, 100002, "未认证或凭证已过期");
        HttpResult list = getUsers(admin, "pageSize=200");
        assertThat(userIds(list.body().path("data").path("list"))).doesNotContain(target);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM auth_credential WHERE user_id = ?", Integer.class, target)).isZero();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_role WHERE user_id = 0 AND role_id = 0 AND is_deleted = 1",
                Integer.class)).isPositive();
        assertThat(countOperationLogs(3, target, 1)).isEqualTo(1);
        Map<String, Object> log = singleOperationLog(target, 3, 1);
        String before = String.valueOf(log.get("change_before"));
        assertThat(before).contains("targetuser016").contains("目标十六").doesNotContain("password");
        Map<String, Object> deletedRow = jdbcTemplate.queryForMap(
                "SELECT login_account, real_name, dept_id, enable_status, is_deleted, delete_token FROM user_account WHERE id = ?",
                target);
        assertThat(deletedRow.get("login_account")).isEqualTo("");
        assertThat(deletedRow.get("real_name")).isEqualTo("");
        assertThat(((Number) deletedRow.get("dept_id")).longValue()).isZero();
        assertThat(((Number) deletedRow.get("enable_status")).intValue()).isEqualTo(2);
        assertThat(((Number) deletedRow.get("is_deleted")).intValue()).isEqualTo(1);
        assertThat(((Number) deletedRow.get("delete_token")).longValue()).isEqualTo(target);
    }

    @Test
    @Tag("AC-USER-01-16")
    void deleteCurrentLoginUserRejected() {
        String admin = loginAsAdmin("manager017", 1L, 1, false, PERM_DELETE);
        long selfId = jdbcTemplate.queryForObject(
                "SELECT id FROM user_account WHERE login_account = 'manager017'", Long.class);
        HttpResult result = deleteUser(admin, selfId, 0, "IDEM-DELETE-017");
        assertError(result, 409, 120005, "不可删除当前登录用户");
        assertThat(request("GET", "/v1/auth/session", null, admin, null).status()).isEqualTo(200);
    }

    @Test
    @Tag("AC-USER-01-16")
    void deleteInitialAdminRejected() {
        long initialId = seedUserWithDept("admin_init_018", "初始十八", 1, PWD_VALID_8, 1L, true);
        String operator = loginAsAdmin("manager018", 1L, 1, false, PERM_DELETE);
        HttpResult result = deleteUser(operator, initialId, 0, "IDEM-DELETE-018");
        assertError(result, 409, 120004, "初始超级管理员账号不可删除");
        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT is_deleted, enable_status, version FROM user_account WHERE id = ?", initialId);
        assertThat(((Number) row.get("is_deleted")).intValue()).isZero();
        assertThat(((Number) row.get("enable_status")).intValue()).isEqualTo(1);
        assertThat(((Number) row.get("version")).intValue()).isZero();
    }

    @Test
    @Tag("AC-USER-01-17")
    void userOperationsForbiddenWithoutPermission() {
        long target = seedUserSimple("target019", "目标十九", 1, PWD_VALID_8);
        String plain = loginToken("target019", PWD_VALID_8);
        int before = activeUserCount();
        assertError(getUsers(plain, null), 403, 100003, "无操作权限");
        assertError(request("GET", "/v1/users/" + target, null, plain, null), 403, 100003, "无操作权限");
        assertError(createUser(plain, createUserBody("new019", "新用户", "1", List.of(), PWD_VALID_8),
                "IDEM-FORBID-019A"), 403, 100003, "无操作权限");
        assertError(deleteUser(plain, target, 0, "IDEM-FORBID-019B"), 403, 100003, "无操作权限");
        assertThat(activeUserCount()).isEqualTo(before);
        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT version, is_deleted FROM user_account WHERE id = ?", target);
        assertThat(((Number) row.get("version")).intValue()).isZero();
        assertThat(((Number) row.get("is_deleted")).intValue()).isZero();
        Integer failureAudits = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_operation_log WHERE module_type = 2 AND result_status = 2 "
                        + "AND failure_reason LIKE '%无操作权限%'", Integer.class);
        assertThat(failureAudits).isGreaterThanOrEqualTo(4);
    }

    @Test
    @Tag("AC-USER-01-18")
    void deptScopedAdminCannotListOrViewOtherDeptUser() {
        long d2 = insertDept(1L, "其他部门", 1);
        long u1 = seedUserSimple("u_dept_020", "本部门用户", 1, PWD_VALID_8);
        long u2 = seedUserWithDept("u_other_020", "其他部门用户", 1, PWD_VALID_8, d2, false);
        String deptAdmin = loginAsAdmin("deptadmin020", 1L, 3, false, PERM_LIST);
        HttpResult list = getUsers(deptAdmin, "pageSize=200");
        assertThat(list.status()).isEqualTo(200);
        List<Long> ids = userIds(list.body().path("data").path("list"));
        assertThat(ids).contains(u1).doesNotContain(u2);
        assertError(request("GET", "/v1/users/" + u2, null, deptAdmin, null), 403, 100003, "无操作权限");
    }

    @Test
    @Tag("AC-USER-01-18")
    void deptScopedAdminWriteOperationsOnOtherDeptUserForbidden() {
        long d2 = insertDept(1L, "其他部门二", 1);
        long r1 = seedRole("ROLE_OTHER_021", 1, 1);
        long target = seedUserWithDept("target021", "目标二十一", 1, PWD_VALID_8, d2, false);
        bindUserRole(target, r1);
        String targetToken = loginToken("target021", PWD_VALID_8);
        String deptAdmin = loginAsAdmin("deptadmin021", 1L, 3, false,
                PERM_UPDATE, PERM_STATUS, PERM_RESET, PERM_DELETE);
        assertError(updateUser(deptAdmin, target, updateBody("目标二十一", String.valueOf(d2),
                List.of(String.valueOf(r1)), "ENABLED", 0), "IDEM-DS-021A"), 403, 100003, "无操作权限");
        assertError(updateStatus(deptAdmin, target, "DISABLED", 0, "IDEM-DS-021B"),
                403, 100003, "无操作权限");
        assertError(resetPassword(deptAdmin, target, PWD_NEW_VALID, 0, "IDEM-DS-021C"),
                403, 100003, "无操作权限");
        assertError(deleteUser(deptAdmin, target, 0, "IDEM-DS-021D"), 403, 100003, "无操作权限");
        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT real_name, dept_id, enable_status, version, is_deleted FROM user_account WHERE id = ?", target);
        assertThat(row.get("real_name")).isEqualTo("目标二十一");
        assertThat(((Number) row.get("enable_status")).intValue()).isEqualTo(1);
        assertThat(((Number) row.get("version")).intValue()).isZero();
        assertThat(((Number) row.get("is_deleted")).intValue()).isZero();
        assertThat(request("GET", "/v1/auth/session", null, targetToken, null).status()).isEqualTo(200);
        String captchaId = issueCaptchaData().path("captchaId").asText();
        assertThat(login("target021", PWD_VALID_8, captchaId, FIXED_CAPTCHA_CODE).status()).isEqualTo(200);
    }

    @Test
    @Tag("AC-USER-01-18")
    void deptScopedAdminCannotCreateUserInOtherDept() {
        long d2 = insertDept(1L, "其他部门三", 1);
        String deptAdmin = loginAsAdmin("deptadmin022", 1L, 3, false, PERM_CREATE);
        HttpResult result = createUser(deptAdmin, createUserBody(
                "test_user_022", "测试二十二", String.valueOf(d2), List.of(), PWD_VALID_8), "IDEM-DS-022");
        assertError(result, 403, 100003, "无操作权限");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_account WHERE login_account = 'test_user_022'", Integer.class))
                .isZero();
    }

    @Test
    @Tag("AC-USER-01-19")
    void initializationCreatesSingletonsAndIsIdempotent() {
        jdbcTemplate.update("DELETE FROM dept_node");
        SystemInitCommand command = new SystemInitCommand("根部门", "init_admin_023", "初始管理员", PWD_VALID_8);
        var first = systemInitializationApi.initialize(command);
        assertThat(first.initialized()).isTrue();
        assertThat(count("SELECT COUNT(*) FROM dept_node WHERE is_root = 1")).isEqualTo(1);
        assertThat(count("SELECT COUNT(*) FROM role_info WHERE is_builtin = 1 AND is_deleted = 0")).isEqualTo(1);
        assertThat(count("SELECT COUNT(*) FROM user_account WHERE is_initial_admin = 1 AND is_deleted = 0")).isEqualTo(1);
        assertThat(count("SELECT COUNT(*) FROM user_init_marker")).isEqualTo(1);
        Map<String, Object> admin = jdbcTemplate.queryForMap(
                "SELECT id, dept_id, enable_status FROM user_account WHERE is_initial_admin = 1");
        assertThat(((Number) admin.get("dept_id")).longValue()).isEqualTo(first.rootDeptId());
        assertThat(((Number) admin.get("enable_status")).intValue()).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT is_password_change_required FROM auth_credential WHERE user_id = ?",
                Integer.class, ((Number) admin.get("id")).longValue())).isEqualTo(1);
        var second = systemInitializationApi.initialize(command);
        assertThat(second.initialized()).isFalse();
        assertThat(count("SELECT COUNT(*) FROM dept_node WHERE is_root = 1")).isEqualTo(1);
        assertThat(count("SELECT COUNT(*) FROM role_info WHERE is_builtin = 1 AND is_deleted = 0")).isEqualTo(1);
        assertThat(count("SELECT COUNT(*) FROM user_account WHERE is_initial_admin = 1 AND is_deleted = 0")).isEqualTo(1);
        assertThat(count("SELECT COUNT(*) FROM user_init_marker")).isEqualTo(1);
    }
}
