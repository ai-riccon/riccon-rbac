package com.riccon.rbac.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import com.riccon.rbac.audit.api.OperationLogCommand;
import com.riccon.rbac.platform.AbstractIntegrationTest.HttpResult;

/**
 * 用户管理接口集成测试（TC-USER-01-024 至 038 与 AC-USER-01-20 等）：覆盖完整信息、幂等矩阵、删除回滚与字段校验。
 */
@ExtendWith(OutputCaptureExtension.class)
class UserApiIT extends AbstractUserApiIT {

    @Test
    @Tag("AC-USER-01-20")
    void filterByAccountAndNameReturnsMaskedUserDetail() {
        long target = seedUserSimple("zhangsan", "张三", 1, PWD_VALID_8);
        String admin = loginAsAdmin("admin_filter_024", 1L, 1, false, PERM_LIST);
        HttpResult byAccount = getUsers(admin, "loginAccount=zhang&pageSize=20");
        assertThat(byAccount.status()).isEqualTo(200);
        assertThat(findByLoginMask(byAccount.body().path("data").path("list"), "z***n")).isNotNull();
        HttpResult byName = getUsers(admin, "realName=%E5%BC%A0&pageSize=20");
        assertThat(byName.status()).isEqualTo(200);
        assertThat(findByLoginMask(byName.body().path("data").path("list"), "z***n")).isNotNull();
        HttpResult detail = request("GET", "/v1/users/" + target, null, admin, null);
        assertThat(detail.status()).isEqualTo(200);
        assertThat(detail.body().path("data").path("loginAccount").asText()).isEqualTo("z***n");
        assertThat(detail.body().path("data").path("realName").asText()).isEqualTo("张*");
        assertThat(detail.rawBody()).doesNotContain("zhangsan", "张三");
    }

    @Test
    @Tag("AC-USER-01-20")
    void sensitiveDataAdminViewsFullInfoAndAuditSuccess() {
        long target = seedUserSimple("zhangsan", "张三", 1, PWD_VALID_8);
        String secAdmin = loginAsAdmin("secadmin025", 1L, 1, true);
        HttpResult result = fullInfo(secAdmin, target);
        assertThat(result.status()).as(result.rawBody()).isEqualTo(200);
        assertThat(result.body().path("data").path("loginAccount").asText()).isEqualTo("zhangsan");
        assertThat(result.body().path("data").path("realName").asText()).isEqualTo("张三");
        assertThat(countOperationLogs(12, target, 1)).isEqualTo(1);
        Map<String, Object> log = singleOperationLog(target, 12, 1);
        assertThat(log.get("target_type").toString()).isEqualTo("1");
        assertThat(log.get("operator_id").toString()).isNotBlank();
        assertThat(log.get("operator_account").toString()).isNotBlank();
        assertThat(log.get("source_ip").toString()).isNotBlank();
        assertThat(log.get("result_status").toString()).isEqualTo("1");
    }

    @Test
    @Tag("AC-USER-01-20")
    void adminWithoutSensitivePermissionFullInfoForbiddenAndAuditFailure() {
        long target = seedUserSimple("zhangsan", "张三", 1, PWD_VALID_8);
        String admin = loginAsAdmin("normaladmin026", 1L, 1, false, PERM_LIST);
        HttpResult result = fullInfo(admin, target);
        assertError(result, 403, 100003, "无操作权限");
        assertThat(result.rawBody()).doesNotContain("zhangsan", "张三");
        assertThat(countOperationLogs(12, target, 2)).isEqualTo(1);
        Map<String, Object> log = singleOperationLog(target, 12, 2);
        assertThat(String.valueOf(log.get("failure_reason"))).contains("无权限");
    }

    @Test
    @Tag("AC-USER-01-03")
    void createUserSameKeyReplayReturnsFirstResult() {
        String admin = loginAsAdmin("admin_idem_028", 1L, 1, false, PERM_CREATE, PERM_LIST);
        Map<String, Object> body = createUserBody("test_user_028", "测试二十八", "1", List.of(), PWD_VALID_8);
        HttpResult first = createUser(admin, body, "IDEM-USER-028");
        assertThat(first.status()).isEqualTo(200);
        HttpResult second = createUser(admin, body, "IDEM-USER-028");
        assertThat(second.status()).isEqualTo(200);
        assertThat(header(second, "Idempotent-Replay")).isEqualTo("true");
        assertThat(second.body().path("data").path("userId").asText())
                .isEqualTo(first.body().path("data").path("userId").asText());
        assertThat(count("SELECT COUNT(*) FROM user_account WHERE login_account = 'test_user_028' AND is_deleted = 0"))
                .isEqualTo(1);
        Long userId = jdbcTemplate.queryForObject(
                "SELECT id FROM user_account WHERE login_account = 'test_user_028'", Long.class);
        assertThat(countOperationLogs(1, userId, 1)).isEqualTo(1);
    }

    @Test
    @Tag("AC-USER-01-03")
    void createUserSameKeyDifferentPayloadConflict() {
        String admin = loginAsAdmin("admin_idem_029", 1L, 1, false, PERM_CREATE);
        HttpResult first = createUser(admin, createUserBody(
                "test_user_029", "测试甲", "1", List.of(), PWD_VALID_8), "IDEM-USER-029");
        assertThat(first.status()).isEqualTo(200);
        HttpResult conflict = createUser(admin, createUserBody(
                "test_user_029", "测试乙", "1", List.of(), PWD_VALID_8), "IDEM-USER-029");
        assertError(conflict, 409, 100006, "幂等键对应的请求参数不一致");
        assertThat(header(conflict, "Idempotent-Replay")).isNull();
        assertThat(count("SELECT COUNT(*) FROM user_account WHERE login_account = 'test_user_029' AND is_deleted = 0"))
                .isEqualTo(1);
    }

    @Test
    @Tag("AC-USER-01-03")
    void createUserCrossUserSameKeyConflict() {
        String admin1 = loginAsAdmin("admin_idem_030a", 1L, 1, false, PERM_CREATE);
        String admin2 = loginAsAdmin("admin_idem_030b", 1L, 1, false, PERM_CREATE);
        HttpResult first = createUser(admin1, createUserBody(
                "test_user_030", "测试三十", "1", List.of(), PWD_VALID_8), "IDEM-USER-030");
        assertThat(first.status()).isEqualTo(200);
        HttpResult conflict = createUser(admin2, createUserBody(
                "test_user_030b", "测试三十B", "1", List.of(), PWD_VALID_8), "IDEM-USER-030");
        assertError(conflict, 409, 100006, "幂等键对应的请求参数不一致");
        assertThat(header(conflict, "Idempotent-Replay")).isNull();
        assertThat(count("SELECT COUNT(*) FROM user_account WHERE login_account = 'test_user_030b'")).isZero();
    }

    @Test
    @Tag("AC-USER-01-03")
    void createUserMissingIdempotencyKeyRejected() {
        String admin = loginAsAdmin("admin_idem_031", 1L, 1, false, PERM_CREATE);
        HttpResult result = createUser(admin, createUserBody(
                "test_user_031", "测试三十一", "1", List.of(), PWD_VALID_8), null);
        assertError(result, 400, 100001, "请求参数不合法");
        assertThat(count("SELECT COUNT(*) FROM user_account WHERE login_account = 'test_user_031'")).isZero();
    }

    @Test
    @Tag("AC-USER-01-08")
    void userWriteStaleVersionConflict() {
        long roleId = seedRole("ROLE_CONFLICT_032", 1, 1);
        long target = seedUserSimple("targetuser032", "目标三十二", 1, PWD_VALID_8);
        bindUserRole(target, roleId);
        jdbcTemplate.update("UPDATE user_account SET version = 5 WHERE id = ?", target);
        String admin = loginAsAdmin("admin_conflict_032", 1L, 1, false, PERM_UPDATE, PERM_STATUS, PERM_DELETE);
        assertError(updateUser(admin, target, updateBody("目标三十二", "1",
                List.of(String.valueOf(roleId)), "ENABLED", 4), "IDEM-CONFLICT-032A"),
                409, 100005, "资源状态冲突");
        assertError(updateStatus(admin, target, "DISABLED", 4, "IDEM-CONFLICT-032B"),
                409, 100005, "资源状态冲突");
        assertError(deleteUser(admin, target, 4, "IDEM-CONFLICT-032C"), 409, 100005, "资源状态冲突");
        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT version, enable_status, is_deleted FROM user_account WHERE id = ?", target);
        assertThat(((Number) row.get("version")).intValue()).isEqualTo(5);
        assertThat(((Number) row.get("enable_status")).intValue()).isEqualTo(1);
        assertThat(((Number) row.get("is_deleted")).intValue()).isZero();
    }

    @Test
    @Tag("AC-USER-01-03")
    void createUserRoleIdsOverLimitRejected() {
        String admin = loginAsAdmin("admin_limit_033", 1L, 1, false, PERM_CREATE);
        List<String> roleIds = new ArrayList<>();
        for (int i = 1; i <= 1001; i++) {
            roleIds.add(String.valueOf(i));
        }
        HttpResult result = createUser(admin, createUserBody(
                "test_user_033", "测试三十三", "1", roleIds, PWD_VALID_8), "IDEM-LIMIT-033");
        assertError(result, 400, 100001, "请求参数不合法");
        assertThat(count("SELECT COUNT(*) FROM user_account WHERE login_account = 'test_user_033'")).isZero();
    }

    @Test
    @Tag("AC-USER-01-20")
    void fullInfoAuditWriteFailureReturns100008WithoutData(CapturedOutput output) {
        long target = seedUserSimple("zhangsan", "张三", 1, PWD_VALID_8);
        String secAdmin = loginAsAdmin("secadmin034", 1L, 1, true);
        AtomicInteger attempts = new AtomicInteger();
        doAnswer(invocation -> {
            OperationLogCommand command = invocation.getArgument(0);
            if (command.operationType() == 12) {
                attempts.incrementAndGet();
                throw new IllegalStateException("audit database unavailable");
            }
            return invocation.callRealMethod();
        }).when(auditWriterSpy).writeOperationLog(any(OperationLogCommand.class));
        HttpResult result = fullInfo(secAdmin, target);
        assertError(result, 500, 100008, "操作审计记录写入失败，操作未完成");
        assertThat(result.rawBody()).doesNotContain("zhangsan", "张三", "loginAccount", "realName");
        assertThat(attempts.get()).isEqualTo(4);
        assertThat(output.getAll()).contains("P1-ALERT");
    }

    @Test
    @Tag("AC-USER-01-15")
    void deleteUserTransactionRollbackOnCredentialPurgeFailure() {
        long target = seedUserSimple("targetuser035", "目标三十五", 1, PWD_VALID_8);
        bindUserRole(target, seedRole("ROLE_DELETE_035", 1, 1));
        String targetToken = loginToken("targetuser035", PWD_VALID_8);
        String admin = loginAsAdmin("admin_delete_035", 1L, 1, false, PERM_DELETE);
        doThrow(new IllegalStateException("credential purge failed"))
                .when(authCredentialAdminMapperSpy).deleteByUserId(target);
        HttpResult result = deleteUser(admin, target, 0, "IDEM-DELETE-035");
        assertThat(result.status()).isEqualTo(500);
        assertThat(result.body().path("code").asInt()).isEqualTo(100500);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT is_deleted FROM user_account WHERE id = ?", Integer.class, target)).isZero();
        assertThat(count("SELECT COUNT(*) FROM user_role WHERE user_id = ? AND is_deleted = 0", target)).isPositive();
        assertThat(count("SELECT COUNT(*) FROM auth_credential WHERE user_id = ?", target)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT session_status FROM auth_session WHERE user_id = ?", Integer.class, target)).isEqualTo(1);
        assertThat(request("GET", "/v1/auth/session", null, targetToken, null).status()).isEqualTo(200);
        assertThat(countOperationLogs(3, target, 1)).isZero();
    }

    @Test
    @Tag("AC-USER-01-19")
    void flywayMigrateFreshDatabaseCreatesAllBusinessTablesIdempotently() {
        jdbcTemplate.update("DELETE FROM dept_node");
        assertThat(flyway.migrate().migrationsExecuted).isZero();
        flyway.validate();
        List<String> tables = jdbcTemplate.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE table_schema = DATABASE() "
                        + "AND table_name <> 'flyway_schema_history'", String.class);
        assertThat(tables).hasSize(17);
        assertThat(tables).contains("user_account", "user_role", "user_init_marker", "auth_credential",
                "auth_session", "role_info", "role_menu", "role_data_scope_dept", "dept_node", "menu_node",
                "config_dict_type", "config_dict_item", "config_param", "audit_operation_log",
                "audit_login_log", "platform_idempotency_record", "auth_security_policy");
        assertThat(count("SELECT COUNT(*) FROM user_init_marker")).isZero();
        assertThat(count("SELECT COUNT(*) FROM dept_node")).isZero();
        assertThat(count("SELECT COUNT(*) FROM role_info")).isZero();
        assertThat(count("SELECT COUNT(*) FROM user_account")).isZero();
    }

    @Test
    @Tag("AC-USER-01-15")
    void userCredentialCollaborationWithAuthAndAuditInternalApis() {
        long roleId = seedRole("ROLE_COLLAB_037", 1, 1);
        String admin = loginAsAdmin("admin_collab_037", 1L, 1, false, PERM_CREATE, PERM_RESET, PERM_DELETE);
        HttpResult created = createUser(admin, createUserBody(
                "test_user_037", "测试三十七", "1", List.of(String.valueOf(roleId)), PWD_VALID_8),
                "IDEM-COLLAB-037A");
        assertThat(created.status()).as(created.rawBody()).isEqualTo(200);
        long userId = created.body().path("data").path("userId").asLong();
        Map<String, Object> credential = jdbcTemplate.queryForMap(
                "SELECT password_hash, is_password_change_required FROM auth_credential WHERE user_id = ?", userId);
        assertThat(String.valueOf(credential.get("password_hash"))).matches("^\\$2[aby]\\$.*");
        assertThat(String.valueOf(credential.get("password_hash"))).doesNotContain(PWD_VALID_8);
        assertThat(((Number) credential.get("is_password_change_required")).intValue()).isEqualTo(1);
        String targetToken = loginToken("test_user_037", PWD_VALID_8);
        HttpResult deleted = deleteUser(admin, userId, 0, "IDEM-COLLAB-037B");
        assertThat(deleted.status()).as(deleted.rawBody()).isEqualTo(200);
        assertThat(deleted.body().path("code").asInt()).isZero();
        assertThat(count("SELECT COUNT(*) FROM auth_credential WHERE user_id = ?", userId)).isZero();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT session_status FROM auth_session WHERE user_id = ?", Integer.class, userId)).isNotEqualTo(1);
        assertError(getUsers(targetToken, null), 401, 100002, "未认证或凭证已过期");
        assertThat(countOperationLogs(1, userId, 1)).isEqualTo(1);
        assertThat(countOperationLogs(3, userId, 1)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForList(
                "SELECT change_after FROM audit_operation_log WHERE module_type = 2 AND target_id = ?",
                String.class, String.valueOf(userId)).toString()).doesNotContain(PWD_VALID_8, "password");
    }

    @Test
    @Tag("AC-USER-01-03")
    void userWriteEndpointsIdempotencyMatrix() {
        long roleId = seedRole("ROLE_MATRIX_038", 1, 1);
        String admin1 = loginAsAdmin("admin_matrix_038a", 1L, 1, false,
                PERM_CREATE, PERM_UPDATE, PERM_STATUS, PERM_RESET, PERM_DELETE);
        String admin2 = loginAsAdmin("admin_matrix_038b", 1L, 1, false,
                PERM_CREATE, PERM_UPDATE, PERM_STATUS, PERM_RESET, PERM_DELETE);

        // POST /v1/users
        Map<String, Object> createBody = createUserBody(
                "matrix_user_038", "矩阵用户", "1", List.of(String.valueOf(roleId)), PWD_VALID_8);
        HttpResult c1 = createUser(admin1, createBody, "IDEM-MATRIX-038-CREATE");
        assertThat(c1.status()).isEqualTo(200);
        HttpResult cReplay = createUser(admin1, createBody, "IDEM-MATRIX-038-CREATE");
        assertReplay(c1, cReplay);
        Map<String, Object> createConflictBody = createUserBody(
                "matrix_user_038", "矩阵用户改", "1", List.of(String.valueOf(roleId)), PWD_VALID_8);
        assertConflict(createUser(admin1, createConflictBody, "IDEM-MATRIX-038-CREATE"));
        assertConflict(createUser(admin2, createBody, "IDEM-MATRIX-038-CREATE"));
        long createdId = c1.body().path("data").path("userId").asLong();
        assertThat(count("SELECT COUNT(*) FROM user_account WHERE login_account = 'matrix_user_038'")).isEqualTo(1);
        assertThat(countOperationLogs(1, createdId, 1)).isEqualTo(1);

        // PUT /v1/users/{id}
        Map<String, Object> updateBody = updateBody("矩阵用户一", "1", List.of(String.valueOf(roleId)), "ENABLED", 0);
        HttpResult u1 = updateUser(admin1, createdId, updateBody, "IDEM-MATRIX-038-UPDATE");
        assertThat(u1.status()).as(u1.rawBody()).isEqualTo(200);
        assertReplay(u1, updateUser(admin1, createdId, updateBody, "IDEM-MATRIX-038-UPDATE"));
        assertConflict(updateUser(admin1, createdId, updateBody("矩阵用户二", "1",
                List.of(String.valueOf(roleId)), "ENABLED", 0), "IDEM-MATRIX-038-UPDATE"));
        assertConflict(updateUser(admin2, createdId, updateBody, "IDEM-MATRIX-038-UPDATE"));
        assertThat(countOperationLogs(2, createdId, 1)).isEqualTo(1);

        // PUT /v1/users/{id}/status
        HttpResult s1 = updateStatus(admin1, createdId, "DISABLED", 1, "IDEM-MATRIX-038-STATUS");
        assertThat(s1.status()).as(s1.rawBody()).isEqualTo(200);
        assertReplay(s1, updateStatus(admin1, createdId, "DISABLED", 1, "IDEM-MATRIX-038-STATUS"));
        assertConflict(updateStatus(admin1, createdId, "ENABLED", 1, "IDEM-MATRIX-038-STATUS"));
        assertConflict(updateStatus(admin2, createdId, "DISABLED", 1, "IDEM-MATRIX-038-STATUS"));
        assertThat(countOperationLogs(5, createdId, 1)).isEqualTo(1);

        // POST /v1/users/{id}/password-reset
        HttpResult p1 = resetPassword(admin1, createdId, PWD_NEW_VALID, 2, "IDEM-MATRIX-038-RESET");
        assertThat(p1.status()).as(p1.rawBody()).isEqualTo(200);
        assertReplay(p1, resetPassword(admin1, createdId, PWD_NEW_VALID, 2, "IDEM-MATRIX-038-RESET"));
        assertConflict(resetPassword(admin1, createdId, "Other123", 3, "IDEM-MATRIX-038-RESET"));
        assertConflict(resetPassword(admin2, createdId, PWD_NEW_VALID, 2, "IDEM-MATRIX-038-RESET"));
        assertThat(countOperationLogs(8, createdId, 1)).isEqualTo(1);

        // DELETE /v1/users/{id}
        HttpResult d1 = deleteUser(admin1, createdId, 3, "IDEM-MATRIX-038-DELETE");
        assertThat(d1.status()).as(d1.rawBody()).isEqualTo(200);
        assertReplay(d1, deleteUser(admin1, createdId, 3, "IDEM-MATRIX-038-DELETE"));
        assertConflict(deleteUser(admin1, createdId, 2, "IDEM-MATRIX-038-DELETE"));
        assertConflict(deleteUser(admin2, createdId, 3, "IDEM-MATRIX-038-DELETE"));
        assertThat(countOperationLogs(3, createdId, 1)).isEqualTo(1);
    }
}
