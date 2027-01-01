package com.riccon.rbac.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import com.riccon.rbac.audit.api.LoginLogCommand;
import com.riccon.rbac.audit.application.writer.AuditWriterImpl;
import com.riccon.rbac.auth.domain.TokenDigest;

/**
 * 会话生命周期、退出登录、在线会话列表与按用户强制下线接口集成测试，
 * 覆盖 AC-AUTH-01-12 至 AC-AUTH-01-18 及强制下线幂等与事务回滚（TC-AUTH-01-012 至 027）。
 */
class AuthSessionApiIT extends AbstractAuthSessionApiIT {

    private static final String ADMIN_ACCOUNT = "admin";
    private static final String ADMIN_REAL_NAME = "管理员A";
    private static final String TARGET_ACCOUNT = "zhangsan";
    private static final String TARGET_REAL_NAME = "张三";
    private static final String SECOND_ACCOUNT = "lisi";
    private static final String SECOND_REAL_NAME = "李四";

    @MockitoSpyBean
    private AuditWriterImpl auditWriter;

    @BeforeEach
    void resetAuditFault() {
        reset(auditWriter);
    }

    @Test
    @Tag("AC-AUTH-01-12")
    void idleThirtyMinutesInvalidatesSession() {
        String password = newTestPassword();
        long userId = seedEnabledUser(TARGET_ACCOUNT, TARGET_REAL_NAME, password);
        grantPermissions(userId, "ROLE_IDLE_RBAC", "sys:test:query");
        String token = loginAndGetToken(TARGET_ACCOUNT, password);
        String digest = TokenDigest.sha256Hex(token);

        clock.advance(Duration.ofMinutes(30));
        HttpResult protectedResult = getJson("/v1/platform-probe/query", token, null);
        HttpResult sessionResult = getJson("/v1/auth/session", token, null);

        assertThat(protectedResult.status()).isEqualTo(401);
        assertThat(protectedResult.body().path("code").asInt()).isEqualTo(100002);
        assertThat(protectedResult.body().path("message").asText()).isEqualTo("未认证或凭证已过期");
        assertThat(protectedResult.body().path("data").isNull()).isTrue();
        assertThat(sessionResult.status()).isEqualTo(401);
        assertThat(sessionResult.body().path("code").asInt()).isEqualTo(100002);
        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT session_status, invalid_time FROM auth_session WHERE user_id = ?", userId);
        assertThat(((Number) row.get("session_status")).intValue()).isEqualTo(2);
        assertThat(row.get("invalid_time")).isNotNull();
        assertThat(redisTemplate.hasKey("rbac:auth:session:" + digest)).isFalse();
    }

    @Test
    @Tag("AC-AUTH-01-13")
    void absoluteEightHoursInvalidatesEvenWithActivity() {
        String password = newTestPassword();
        seedEnabledUser(TARGET_ACCOUNT, TARGET_REAL_NAME, password);
        String token = loginAndGetToken(TARGET_ACCOUNT, password);

        for (int minute = 10; minute <= 470; minute += 10) {
            clock.advance(Duration.ofMinutes(10));
            HttpResult active = getJson("/v1/auth/session", token, null);
            assertThat(active.status()).as("第 %d 分钟会话仍应有效", minute).isEqualTo(200);
            assertThat(active.body().path("code").asInt()).isZero();
        }
        clock.advance(Duration.ofMinutes(10));
        HttpResult rejected = getJson("/v1/platform-probe/query", token, null);
        HttpResult sessionRejected = getJson("/v1/auth/session", token, null);

        assertThat(rejected.status()).isEqualTo(401);
        assertThat(rejected.body().path("code").asInt()).isEqualTo(100002);
        assertThat(rejected.body().path("message").asText()).isEqualTo("未认证或凭证已过期");
        assertThat(rejected.body().path("data").isNull()).isTrue();
        assertThat(sessionRejected.status()).isEqualTo(401);
        assertThat(sessionRejected.body().path("code").asInt()).isEqualTo(100002);
    }

    @Test
    @Tag("AC-AUTH-01-14")
    void withinTenMinutesAuthorizedRequestSucceeds() {
        String password = newTestPassword();
        long userId = seedEnabledUser(TARGET_ACCOUNT, TARGET_REAL_NAME, password);
        grantPermissions(userId, "ROLE_ACTIVE_RBAC", "sys:test:query");
        String token = loginAndGetToken(TARGET_ACCOUNT, password);

        clock.advance(Duration.ofMinutes(10));
        HttpResult result = getJson("/v1/platform-probe/query", token, null);
        HttpResult sessionContext = getJson("/v1/auth/session", token, null);

        assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().path("code").asInt()).isZero();
        assertThat(result.body().path("data").path("userId").asText()).isEqualTo(String.valueOf(userId));
        assertThat(result.rawBody()).doesNotContainIgnoringCase("password");
        LocalDateTime lastActive = jdbcTemplate.queryForObject(
                "SELECT last_active_time FROM auth_session WHERE user_id = ?", LocalDateTime.class, userId);
        assertThat(lastActive).isEqualTo(nowLocal());
        assertThat(sessionContext.status()).isEqualTo(200);
        assertThat(sessionContext.body().path("data").path("userId").asText()).isEqualTo(String.valueOf(userId));
        assertThat(sessionContext.body().path("data").path("loginAccount").asText()).isEqualTo("z***n");
        assertThat(sessionContext.body().path("data").path("realName").asText()).isEqualTo("张*");
        assertThat(sessionContext.body().path("data").path("deptId").asText()).isEqualTo("1");
        assertThat(sessionContext.body().path("data").path("passwordChangeRequired").asBoolean()).isFalse();
        assertThat(sessionContext.body().path("data").path("passwordExpired").asBoolean()).isFalse();
    }

    @Test
    @Tag("AC-AUTH-01-15")
    void logoutInvalidatesSessionAndWritesLogoutLog() {
        String password = newTestPassword();
        long userId = seedEnabledUser(TARGET_ACCOUNT, TARGET_REAL_NAME, password);
        grantPermissions(userId, "ROLE_LOGOUT_RBAC", "sys:test:query");
        String token = loginAndGetToken(TARGET_ACCOUNT, password);
        String digest = TokenDigest.sha256Hex(token);

        HttpResult logout = postJson("/v1/auth/logout", null, token, null);
        HttpResult afterLogout = getJson("/v1/platform-probe/query", token, null);
        HttpResult sessionAfterLogout = getJson("/v1/auth/session", token, null);

        assertThat(logout.status()).isEqualTo(200);
        assertThat(logout.body().path("code").asInt()).isZero();
        assertThat(logout.body().path("message").asText()).isEqualTo("success");
        assertThat(logout.body().path("data").isNull()).isTrue();
        assertThat(afterLogout.status()).isEqualTo(401);
        assertThat(afterLogout.body().path("code").asInt()).isEqualTo(100002);
        assertThat(sessionAfterLogout.status()).isEqualTo(401);
        assertThat(sessionAfterLogout.body().path("code").asInt()).isEqualTo(100002);
        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT session_status, invalid_time FROM auth_session WHERE user_id = ?", userId);
        assertThat(((Number) row.get("session_status")).intValue()).isEqualTo(3);
        assertThat(row.get("invalid_time")).isNotNull();
        assertThat(redisTemplate.hasKey("rbac:auth:session:" + digest)).isFalse();
        Map<String, Object> log = jdbcTemplate.queryForMap(
                "SELECT login_account, result_status FROM audit_login_log "
                        + "WHERE event_type = 3 ORDER BY id DESC LIMIT 1");
        assertThat(String.valueOf(log.get("login_account"))).isEqualTo(TARGET_ACCOUNT);
        assertThat(((Number) log.get("result_status")).intValue()).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_login_log WHERE event_type = 3", Integer.class)).isEqualTo(1);
    }

    @Test
    @Tag("AC-AUTH-01-16")
    void onlineSessionsListReturnsFieldsAndOrder() {
        String adminPassword = newTestPassword();
        long adminId = seedEnabledUser(ADMIN_ACCOUNT, ADMIN_REAL_NAME, adminPassword);
        grantPermissions(adminId, "ROLE_ONLINE_LIST", "sys:session:list");
        String targetPassword = newTestPassword();
        long targetId = seedEnabledUser(TARGET_ACCOUNT, TARGET_REAL_NAME, targetPassword);
        String secondPassword = newTestPassword();
        long secondId = seedEnabledUser(SECOND_ACCOUNT, SECOND_REAL_NAME, secondPassword);
        String targetToken = loginAndGetToken(TARGET_ACCOUNT, targetPassword);
        String secondToken = loginAndGetTokenAt(SECOND_ACCOUNT, secondPassword, Duration.ofMinutes(1));
        String adminToken = loginAndGetTokenAt(ADMIN_ACCOUNT, adminPassword, Duration.ofMinutes(1));

        HttpResult result = getJson("/v1/auth/online-sessions?pageNum=1&pageSize=20", adminToken, null);

        assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().path("code").asInt()).isZero();
        assertThat(result.body().path("data").path("total").asInt()).isEqualTo(3);
        var list = result.body().path("data").path("list");
        assertThat(list.size()).isEqualTo(3);
        assertThat(list.get(0).path("userId").asText()).isEqualTo(String.valueOf(adminId));
        assertThat(list.get(0).path("loginAccount").asText()).isEqualTo("a***n");
        assertThat(list.get(1).path("userId").asText()).isEqualTo(String.valueOf(secondId));
        assertThat(list.get(1).path("loginAccount").asText()).isEqualTo("l***i");
        assertThat(list.get(2).path("userId").asText()).isEqualTo(String.valueOf(targetId));
        assertThat(list.get(2).path("loginAccount").asText()).isEqualTo("z***n");
        for (int index = 0; index < list.size(); index++) {
            assertThat(list.get(index).path("loginTime").asText()).isNotBlank();
            assertThat(OffsetDateTime.parse(list.get(index).path("loginTime").asText())).isNotNull();
            assertThat(list.get(index).path("lastActiveTime").asText()).isNotBlank();
            assertThat(list.get(index).path("sourceIp").asText()).isNotBlank();
        }
        assertThat(result.rawBody())
                .doesNotContain(targetToken)
                .doesNotContain(secondToken)
                .doesNotContain(adminToken);
    }

    @Test
    @Tag("AC-AUTH-01-16")
    void onlineSessionsListFiltersAndValidatesPagination() {
        String adminPassword = newTestPassword();
        long adminId = seedEnabledUser(ADMIN_ACCOUNT, ADMIN_REAL_NAME, adminPassword);
        grantPermissions(adminId, "ROLE_ONLINE_FILTER", "sys:session:list");
        String targetPassword = newTestPassword();
        seedEnabledUser(TARGET_ACCOUNT, TARGET_REAL_NAME, targetPassword);
        String secondPassword = newTestPassword();
        seedEnabledUser(SECOND_ACCOUNT, SECOND_REAL_NAME, secondPassword);
        loginAndGetToken(TARGET_ACCOUNT, targetPassword);
        loginAndGetTokenAt(SECOND_ACCOUNT, secondPassword, Duration.ofMinutes(1));
        String adminToken = loginAndGetTokenAt(ADMIN_ACCOUNT, adminPassword, Duration.ofMinutes(1));

        HttpResult byAccount = getJson(
                "/v1/auth/online-sessions?loginAccount=zhang&pageNum=1&pageSize=20", adminToken, null);
        HttpResult bySourceIp = getJson(
                "/v1/auth/online-sessions?sourceIp=127.0.0.1&loginAccount=lisi", adminToken, null);
        HttpResult secondPage = getJson(
                "/v1/auth/online-sessions?pageNum=2&pageSize=1", adminToken, null);
        HttpResult pageSizeTooLarge = getJson(
                "/v1/auth/online-sessions?pageNum=1&pageSize=201", adminToken, null);
        HttpResult offsetTooLarge = getJson(
                "/v1/auth/online-sessions?pageNum=502&pageSize=20", adminToken, null);
        String longFilter = "x".repeat(65);
        HttpResult filterTooLong = getJson(
                "/v1/auth/online-sessions?loginAccount=" + longFilter, adminToken, null);

        assertThat(byAccount.status()).isEqualTo(200);
        assertThat(byAccount.body().path("data").path("total").asInt()).isEqualTo(1);
        assertThat(byAccount.body().path("data").path("list").get(0).path("loginAccount").asText())
                .isEqualTo("z***n");
        assertThat(bySourceIp.status()).isEqualTo(200);
        assertThat(bySourceIp.body().path("data").path("total").asInt()).isEqualTo(1);
        assertThat(bySourceIp.body().path("data").path("list").get(0).path("loginAccount").asText())
                .isEqualTo("l***i");
        assertThat(secondPage.status()).isEqualTo(200);
        assertThat(secondPage.body().path("data").path("total").asInt()).isEqualTo(3);
        assertThat(secondPage.body().path("data").path("list").size()).isEqualTo(1);
        assertThat(secondPage.body().path("data").path("list").get(0).path("loginAccount").asText())
                .isEqualTo("l***i");
        assertThat(pageSizeTooLarge.status()).isEqualTo(400);
        assertThat(pageSizeTooLarge.body().path("code").asInt()).isEqualTo(100001);
        assertThat(offsetTooLarge.status()).isEqualTo(400);
        assertThat(offsetTooLarge.body().path("code").asInt()).isEqualTo(100001);
        assertThat(filterTooLong.status()).isEqualTo(400);
        assertThat(filterTooLong.body().path("code").asInt()).isEqualTo(100001);
    }

    @Test
    @Tag("AC-AUTH-01-17")
    void forceOfflineInvalidatesAllTargetSessionsAndWritesLogs() {
        String adminPassword = newTestPassword();
        long adminId = seedEnabledUser(ADMIN_ACCOUNT, ADMIN_REAL_NAME, adminPassword);
        grantPermissions(adminId, "ROLE_FORCE_OFFLINE", "sys:session:force-logout");
        String targetPassword = newTestPassword();
        long targetId = seedEnabledUser(TARGET_ACCOUNT, TARGET_REAL_NAME, targetPassword);
        grantPermissions(targetId, "ROLE_FORCE_TARGET", "sys:test:query");
        String token1 = loginAndGetToken(TARGET_ACCOUNT, targetPassword);
        String token2 = loginAndGetTokenAt(TARGET_ACCOUNT, targetPassword, Duration.ofMinutes(1));
        String adminToken = loginAndGetTokenAt(ADMIN_ACCOUNT, adminPassword, Duration.ofMinutes(1));

        HttpResult result = forceOffline(adminToken, "IDEM-FO-017-KEY", String.valueOf(targetId));

        assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().path("code").asInt()).isZero();
        assertThat(result.body().path("data").path("userId").asText()).isEqualTo(String.valueOf(targetId));
        assertThat(result.body().path("data").path("invalidatedSessionCount").asInt()).isEqualTo(2);
        assertThat(getJson("/v1/platform-probe/query", token1, null).status()).isEqualTo(401);
        assertThat(getJson("/v1/platform-probe/query", token2, null).body().path("code").asInt()).isEqualTo(100002);
        assertThat(sessionCount(targetId, 4)).isEqualTo(2);
        assertThat(redisTemplate.hasKey("rbac:auth:session:" + TokenDigest.sha256Hex(token1))).isFalse();
        assertThat(redisTemplate.hasKey("rbac:auth:session:" + TokenDigest.sha256Hex(token2))).isFalse();
        Map<String, Object> loginLog = jdbcTemplate.queryForMap(
                "SELECT login_account, result_status, operator_id, operator_account, source_ip, operate_time "
                        + "FROM audit_login_log WHERE event_type = 4 ORDER BY id DESC LIMIT 1");
        assertThat(String.valueOf(loginLog.get("login_account"))).isEqualTo(TARGET_ACCOUNT);
        assertThat(((Number) loginLog.get("result_status")).intValue()).isEqualTo(1);
        assertThat(((Number) loginLog.get("operator_id")).longValue()).isEqualTo(adminId);
        assertThat(String.valueOf(loginLog.get("operator_account"))).isEqualTo(ADMIN_ACCOUNT);
        assertThat(String.valueOf(loginLog.get("source_ip"))).isNotBlank();
        assertThat(loginLog.get("operate_time")).isNotNull();
        Map<String, Object> operationLog = jdbcTemplate.queryForMap(
                "SELECT module_type, operation_type, target_type, target_id, result_status, operator_id, "
                        + "operator_account, source_ip, operate_time FROM audit_operation_log "
                        + "WHERE operation_type = 10 ORDER BY id DESC LIMIT 1");
        assertThat(((Number) operationLog.get("module_type")).intValue()).isEqualTo(1);
        assertThat(((Number) operationLog.get("target_type")).intValue()).isEqualTo(1);
        assertThat(String.valueOf(operationLog.get("target_id"))).isEqualTo(String.valueOf(targetId));
        assertThat(((Number) operationLog.get("result_status")).intValue()).isEqualTo(1);
        assertThat(((Number) operationLog.get("operator_id")).longValue()).isEqualTo(adminId);
        assertThat(String.valueOf(operationLog.get("operator_account"))).isEqualTo(ADMIN_ACCOUNT);
        assertThat(String.valueOf(operationLog.get("source_ip"))).isNotBlank();
        assertThat(operationLog.get("operate_time")).isNotNull();
    }

    @Test
    @Tag("AC-AUTH-01-18")
    void onlineSessionListAndForceOfflineForbiddenWithoutPermission() {
        String targetPassword = newTestPassword();
        long targetId = seedEnabledUser(TARGET_ACCOUNT, TARGET_REAL_NAME, targetPassword);
        String targetToken = loginAndGetToken(TARGET_ACCOUNT, targetPassword);
        String normalPassword = newTestPassword();
        seedEnabledUser(SECOND_ACCOUNT, SECOND_REAL_NAME, normalPassword);
        String normalToken = loginAndGetToken(SECOND_ACCOUNT, normalPassword);

        HttpResult listResult = getJson("/v1/auth/online-sessions", normalToken, null);
        HttpResult forceResult = forceOffline(normalToken, "IDEM-FO-018-FORBID", String.valueOf(targetId));
        HttpResult targetSession = getJson("/v1/auth/session", targetToken, null);

        assertThat(listResult.status()).isEqualTo(403);
        assertThat(listResult.body().path("code").asInt()).isEqualTo(100003);
        assertThat(listResult.body().path("message").asText()).isEqualTo("无操作权限");
        assertThat(listResult.body().path("data").isNull()).isTrue();
        assertThat(forceResult.status()).isEqualTo(403);
        assertThat(forceResult.body().path("code").asInt()).isEqualTo(100003);
        assertThat(forceResult.body().path("data").isNull()).isTrue();
        assertThat(targetSession.status()).isEqualTo(200);
        assertThat(targetSession.body().path("code").asInt()).isZero();
        assertThat(sessionCount(targetId, 1)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_login_log WHERE event_type = 4", Integer.class)).isZero();
    }

    @Test
    @Tag("AC-AUTH-01-17")
    void forceOfflineMissingOrInvalidIdempotencyKeyRejected() {
        String adminPassword = newTestPassword();
        long adminId = seedEnabledUser(ADMIN_ACCOUNT, ADMIN_REAL_NAME, adminPassword);
        grantPermissions(adminId, "ROLE_FORCE_KEY", "sys:session:force-logout");
        String targetPassword = newTestPassword();
        long targetId = seedEnabledUser(TARGET_ACCOUNT, TARGET_REAL_NAME, targetPassword);
        String targetToken = loginAndGetToken(TARGET_ACCOUNT, targetPassword);
        String adminToken = loginAndGetToken(ADMIN_ACCOUNT, adminPassword);

        HttpResult missing = forceOffline(adminToken, null, String.valueOf(targetId));
        HttpResult tooShort = forceOffline(adminToken, "key007x", String.valueOf(targetId));
        HttpResult tooLong = forceOffline(adminToken, "k".repeat(65), String.valueOf(targetId));

        for (HttpResult result : new HttpResult[] {missing, tooShort, tooLong}) {
            assertThat(result.status()).isEqualTo(400);
            assertThat(result.body().path("code").asInt()).isEqualTo(100001);
            assertThat(result.body().path("message").asText()).isEqualTo("请求参数不合法");
            assertThat(result.body().path("data").isNull()).isTrue();
        }
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_login_log WHERE event_type = 4", Integer.class)).isZero();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_operation_log WHERE operation_type = 10", Integer.class)).isZero();
        HttpResult targetSession = getJson("/v1/auth/session", targetToken, null);
        assertThat(targetSession.status()).isEqualTo(200);
        assertThat(sessionCount(targetId, 1)).isEqualTo(1);
    }

    @Test
    @Tag("AC-AUTH-01-17")
    void forceOfflineSameKeyReplayReturnsFirstResponseWithReplayHeader() {
        String adminPassword = newTestPassword();
        long adminId = seedEnabledUser(ADMIN_ACCOUNT, ADMIN_REAL_NAME, adminPassword);
        grantPermissions(adminId, "ROLE_FORCE_REPLAY", "sys:session:force-logout");
        String targetPassword = newTestPassword();
        long targetId = seedEnabledUser(TARGET_ACCOUNT, TARGET_REAL_NAME, targetPassword);
        loginAndGetToken(TARGET_ACCOUNT, targetPassword);
        loginAndGetTokenAt(TARGET_ACCOUNT, targetPassword, Duration.ofMinutes(1));
        String adminToken = loginAndGetTokenAt(ADMIN_ACCOUNT, adminPassword, Duration.ofMinutes(1));
        String key = "IDEM-FO-023-REPLAY";

        HttpResult first = forceOffline(adminToken, key, String.valueOf(targetId));
        HttpResult second = forceOffline(adminToken, key, String.valueOf(targetId));

        assertThat(first.status()).isEqualTo(200);
        assertThat(second.status()).isEqualTo(200);
        assertThat(header(first, "Idempotent-Replay")).isIn(null, "false");
        assertThat(header(second, "Idempotent-Replay")).isEqualTo("true");
        assertThat(second.body().path("data").path("userId").asText()).isEqualTo(String.valueOf(targetId));
        assertThat(second.body().path("data").path("invalidatedSessionCount").asInt()).isEqualTo(2);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_login_log WHERE event_type = 4", Integer.class)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_operation_log WHERE operation_type = 10", Integer.class)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM platform_idempotency_record WHERE idempotency_key = ?",
                Integer.class, key)).isEqualTo(1);
    }

    @Test
    @Tag("AC-AUTH-01-17")
    void forceOfflineSameKeyDifferentBodyConflict() {
        String adminPassword = newTestPassword();
        long adminId = seedEnabledUser(ADMIN_ACCOUNT, ADMIN_REAL_NAME, adminPassword);
        grantPermissions(adminId, "ROLE_FORCE_CONFLICT", "sys:session:force-logout");
        String targetPassword = newTestPassword();
        long targetId = seedEnabledUser(TARGET_ACCOUNT, TARGET_REAL_NAME, targetPassword);
        String secondPassword = newTestPassword();
        long secondId = seedEnabledUser(SECOND_ACCOUNT, SECOND_REAL_NAME, secondPassword);
        loginAndGetToken(TARGET_ACCOUNT, targetPassword);
        String secondToken = loginAndGetToken(SECOND_ACCOUNT, secondPassword);
        String adminToken = loginAndGetToken(ADMIN_ACCOUNT, adminPassword);
        String key = "IDEM-FO-024-CONFLICT";

        HttpResult first = forceOffline(adminToken, key, String.valueOf(targetId));
        HttpResult conflict = forceOffline(adminToken, key, String.valueOf(secondId));
        HttpResult secondSession = getJson("/v1/auth/session", secondToken, null);

        assertThat(first.status()).isEqualTo(200);
        assertThat(conflict.status()).isEqualTo(409);
        assertThat(conflict.body().path("code").asInt()).isEqualTo(100006);
        assertThat(conflict.body().path("message").asText()).isEqualTo("幂等键对应的请求参数不一致");
        assertThat(conflict.body().path("data").isNull()).isTrue();
        assertThat(header(conflict, "Idempotent-Replay")).isNull();
        assertThat(secondSession.status()).isEqualTo(200);
        assertThat(sessionCount(secondId, 1)).isEqualTo(1);
    }

    @Test
    @Tag("AC-AUTH-01-17")
    void forceOfflineCrossUserSameKeyConflict() {
        String admin1Password = newTestPassword();
        long admin1Id = seedEnabledUser("adminone", "管理员一", admin1Password);
        grantPermissions(admin1Id, "ROLE_FORCE_ADMIN1", "sys:session:force-logout");
        String admin2Password = newTestPassword();
        long admin2Id = seedEnabledUser("admintwo", "管理员二", admin2Password);
        grantPermissions(admin2Id, "ROLE_FORCE_ADMIN2", "sys:session:force-logout");
        String targetPassword = newTestPassword();
        long targetId = seedEnabledUser(TARGET_ACCOUNT, TARGET_REAL_NAME, targetPassword);
        loginAndGetToken(TARGET_ACCOUNT, targetPassword);
        String admin1Token = loginAndGetToken("adminone", admin1Password);
        String admin2Token = loginAndGetToken("admintwo", admin2Password);
        String key = "IDEM-FO-025-CROSS";

        HttpResult first = forceOffline(admin1Token, key, String.valueOf(targetId));
        HttpResult conflict = forceOffline(admin2Token, key, String.valueOf(targetId));

        assertThat(first.status()).isEqualTo(200);
        assertThat(first.body().path("data").path("invalidatedSessionCount").asInt()).isEqualTo(1);
        assertThat(conflict.status()).isEqualTo(409);
        assertThat(conflict.body().path("code").asInt()).isEqualTo(100006);
        assertThat(conflict.body().path("message").asText()).isEqualTo("幂等键对应的请求参数不一致");
        assertThat(conflict.body().path("data").isNull()).isTrue();
        assertThat(header(conflict, "Idempotent-Replay")).isNull();
    }

    @Test
    @Tag("AC-AUTH-01-17")
    void forceOfflineTransactionRollbackOnLogWriteFailure() {
        String adminPassword = newTestPassword();
        long adminId = seedEnabledUser(ADMIN_ACCOUNT, ADMIN_REAL_NAME, adminPassword);
        grantPermissions(adminId, "ROLE_FORCE_ROLLBACK", "sys:session:force-logout");
        String targetPassword = newTestPassword();
        long targetId = seedEnabledUser(TARGET_ACCOUNT, TARGET_REAL_NAME, targetPassword);
        String targetToken = loginAndGetToken(TARGET_ACCOUNT, targetPassword);
        String adminToken = loginAndGetToken(ADMIN_ACCOUNT, adminPassword);
        doThrow(new IllegalStateException("模拟登录日志写入失败"))
                .when(auditWriter)
                .writeLoginLog(any(LoginLogCommand.class));

        HttpResult result = forceOffline(adminToken, "IDEM-FO-027-ROLLBACK", String.valueOf(targetId));

        assertThat(result.status()).isEqualTo(500);
        assertThat(result.body().path("code").asInt()).isEqualTo(100500);
        assertThat(result.body().path("message").asText()).isEqualTo("系统内部错误");
        assertThat(result.body().path("data").isNull()).isTrue();
        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT session_status, invalid_time FROM auth_session WHERE user_id = ?", targetId);
        assertThat(((Number) row.get("session_status")).intValue()).isEqualTo(1);
        assertThat(row.get("invalid_time")).isNull();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_login_log WHERE event_type = 4", Integer.class)).isZero();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_operation_log WHERE operation_type = 10", Integer.class)).isZero();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM platform_idempotency_record WHERE idempotency_key = ?",
                Integer.class, "IDEM-FO-027-ROLLBACK")).isZero();
        HttpResult targetSession = getJson("/v1/auth/session", targetToken, null);
        assertThat(targetSession.status()).isEqualTo(200);
        assertThat(targetSession.body().path("code").asInt()).isZero();
    }

    private HttpResult forceOffline(String adminToken, String idempotencyKey, String targetUserId) {
        Map<String, String> headers = idempotencyKey == null
                ? Map.of()
                : Map.of("Idempotency-Key", idempotencyKey);
        return postJsonWithHeaders(
                "/v1/auth/force-offline", Map.of("userId", targetUserId), adminToken, headers);
    }
}
