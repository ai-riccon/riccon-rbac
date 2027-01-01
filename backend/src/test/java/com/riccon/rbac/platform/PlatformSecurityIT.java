package com.riccon.rbac.platform;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.support.GeneratedKeyHolder;

import com.riccon.rbac.platform.application.IdempotencyResult;
import com.riccon.rbac.platform.application.IdempotencyService;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * 平台支撑层集成测试：统一信封、traceId、认证过滤、授权拦截、默认拒绝与幂等冲突。
 */
class PlatformSecurityIT extends AbstractIntegrationTest {

    @Autowired
    private IdempotencyService idempotencyService;

    @Test
    void unauthenticatedRequestReturns401With100002Envelope() {
        HttpResult result = getJson("/v1/platform-probe/query", null, "trace-unauth-001");

        assertThat(result.status()).isEqualTo(401);
        assertThat(result.body().path("code").asInt()).isEqualTo(100002);
        assertThat(result.body().path("message").asText()).isEqualTo("未认证或凭证已过期");
        assertThat(result.body().path("data").isNull()).isTrue();
        assertThat(result.body().path("traceId").asText()).isEqualTo("trace-unauth-001");
        assertThat(header(result, "X-Trace-Id")).isEqualTo("trace-unauth-001");
    }

    @Test
    void actuatorHealthEndpointReturns200WithoutAuthentication() {
        HttpResult result = getJson("/actuator/health", null, null);

        assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().path("status").asText()).isEqualTo("UP");
    }

    @Test
    void oauth2DefaultEndpointsAreNotExposed() {
        HttpResult tokenResult = postJson("/oauth2/token", Map.of("grant_type", "client_credentials"), null, null);
        HttpResult discoveryResult = getJson("/.well-known/openid-configuration", null, null);

        assertThat(tokenResult.status()).isEqualTo(404);
        assertThat(discoveryResult.status()).isEqualTo(404);
    }

    @Test
    void invalidLoginRequestReturns400With100001Envelope() {
        HttpResult result = postJson("/v1/auth/login", Map.of(), null, "trace-invalid-001");

        assertThat(result.status()).isEqualTo(400);
        assertThat(result.body().path("code").asInt()).isEqualTo(100001);
        assertThat(result.body().path("message").asText()).isEqualTo("请求参数不合法");
        assertThat(result.body().path("data").isNull()).isTrue();
        assertThat(result.body().path("traceId").asText()).isEqualTo("trace-invalid-001");
    }

    @Test
    void authenticatedWithoutPermissionReturns403With100003() {
        String password = newTestPassword();
        seedEnabledUser("nopermuser", "无权限用户", password);
        String token = loginAndGetToken("nopermuser", password);

        HttpResult result = getJson("/v1/platform-probe/query", token, "trace-forbidden-001");

        assertThat(result.status()).isEqualTo(403);
        assertThat(result.body().path("code").asInt()).isEqualTo(100003);
        assertThat(result.body().path("message").asText()).isEqualTo("无操作权限");
        assertThat(result.body().path("data").isNull()).isTrue();
        assertThat(result.body().path("traceId").asText()).isEqualTo("trace-forbidden-001");
        assertThat(header(result, "X-Trace-Id")).isEqualTo("trace-forbidden-001");
    }

    @Test
    void authenticatedWithEffectivePermissionReturns200AndContext() {
        String password = newTestPassword();
        long userId = seedEnabledUser("permuser", "有权限用户", password);
        long roleId = seedRole("ROLE_QUERY");
        long menuId = seedMenu(0L, "探针查询", 2, "sys:test:query", 1);
        assignPermission(userId, roleId, menuId);
        String token = loginAndGetToken("permuser", password);

        HttpResult result = getJson("/v1/platform-probe/query", token, null);

        assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().path("code").asInt()).isZero();
        assertThat(result.body().path("data").path("userId").asText()).isEqualTo(String.valueOf(userId));
        assertThat(result.body().path("data").path("loginAccount").asText()).isEqualTo("permuser");
        assertThat(result.body().path("traceId").asText()).isNotBlank();
        assertThat(header(result, "X-Trace-Id")).isEqualTo(result.body().path("traceId").asText());
    }

    @Test
    void disabledAncestorMenuDeniesByDefaultAndRecoversWhenEnabled() {
        String password = newTestPassword();
        long userId = seedEnabledUser("menuchilduser", "菜单用户", password);
        long roleId = seedRole("ROLE_MENU_CHAIN");
        long parentId = seedMenu(0L, "禁用目录", 1, null, 2);
        long childId = seedMenu(parentId, "子菜单", 2, "sys:test:query", 1);
        assignPermission(userId, roleId, childId);
        String token = loginAndGetToken("menuchilduser", password);

        HttpResult denied = getJson("/v1/platform-probe/query", token, null);
        jdbcTemplate.update("UPDATE menu_node SET enable_status = 1 WHERE id = ?", parentId);
        HttpResult allowed = getJson("/v1/platform-probe/query", token, null);

        assertThat(denied.status()).isEqualTo(403);
        assertThat(denied.body().path("code").asInt()).isEqualTo(100003);
        assertThat(allowed.status()).isEqualTo(200);
        assertThat(allowed.body().path("code").asInt()).isZero();
    }

    @Test
    void endpointWithoutPermissionAnnotationDefaultDeny() {
        String password = newTestPassword();
        long userId = seedEnabledUser("defaultdenyuser", "默认拒绝用户", password);
        long roleId = seedRole("ROLE_DEFAULT_DENY");
        long menuId = seedMenu(0L, "探针查询", 2, "sys:test:query", 1);
        assignPermission(userId, roleId, menuId);
        String token = loginAndGetToken("defaultdenyuser", password);

        HttpResult result = getJson("/v1/platform-probe/no-permission-annotation", token, null);

        assertThat(result.status()).isEqualTo(403);
        assertThat(result.body().path("code").asInt()).isEqualTo(100003);
        assertThat(result.body().path("message").asText()).isEqualTo("无操作权限");
    }

    @Test
    void disabledUserSessionRejectedWith401And100002() {
        String password = newTestPassword();
        long userId = seedEnabledUser("disableduser", "停用后用户", password);
        long roleId = seedRole("ROLE_DISABLED_SESSION");
        long menuId = seedMenu(0L, "探针查询", 2, "sys:test:query", 1);
        assignPermission(userId, roleId, menuId);
        String token = loginAndGetToken("disableduser", password);
        jdbcTemplate.update("UPDATE user_account SET enable_status = 2 WHERE id = ?", userId);

        HttpResult result = getJson("/v1/platform-probe/query", token, null);

        assertThat(result.status()).isEqualTo(401);
        assertThat(result.body().path("code").asInt()).isEqualTo(100002);
        assertThat(result.body().path("data").isNull()).isTrue();
    }

    @Test
    void idempotencySameKeySameUserSamePayloadReplaysFirstResponse() {
        AtomicInteger actionCalls = new AtomicInteger();
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("targetUserId", "1001");
        request.put("reason", "测试");

        IdempotencyResult<String> first = idempotencyService.execute(
                "TEST_WRITE", "IDEM-KEY-001", 100L, request, String.class,
                () -> "created-" + actionCalls.incrementAndGet());
        IdempotencyResult<String> second = idempotencyService.execute(
                "TEST_WRITE", "IDEM-KEY-001", 100L, request, String.class,
                () -> "created-" + actionCalls.incrementAndGet());

        assertThat(first.replay()).isFalse();
        assertThat(first.data()).isEqualTo("created-1");
        assertThat(second.replay()).isTrue();
        assertThat(second.data()).isEqualTo("created-1");
        assertThat(actionCalls.get()).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM platform_idempotency_record WHERE interface_code = ? AND idempotency_key = ?",
                Integer.class, "TEST_WRITE", "IDEM-KEY-001")).isEqualTo(1);
    }

    @Test
    void idempotencySameKeyDifferentPayloadReturns409With100006() {
        Map<String, Object> firstRequest = Map.of("targetUserId", "1001");
        Map<String, Object> secondRequest = Map.of("targetUserId", "1002");
        idempotencyService.execute(
                "TEST_WRITE", "IDEM-KEY-002", 100L, firstRequest, String.class, () -> "first");

        assertThatThrownBy(() -> idempotencyService.execute(
                "TEST_WRITE", "IDEM-KEY-002", 100L, secondRequest, String.class, () -> "second"))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getErrorCode().getCode()).isEqualTo(100006);
                    assertThat(exception.getErrorCode().getHttpStatus()).isEqualTo(409);
                    assertThat(exception.getMessage()).isEqualTo("幂等键对应的请求参数不一致");
                });
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM platform_idempotency_record WHERE idempotency_key = ?",
                Integer.class, "IDEM-KEY-002")).isEqualTo(1);
    }

    @Test
    void idempotencySameKeyDifferentUserReturns409With100006() {
        Map<String, Object> request = Map.of("targetUserId", "1001");
        idempotencyService.execute(
                "TEST_WRITE", "IDEM-KEY-003", 100L, request, String.class, () -> "first");

        assertThatThrownBy(() -> idempotencyService.execute(
                "TEST_WRITE", "IDEM-KEY-003", 101L, request, String.class, () -> "second"))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getErrorCode().getCode()).isEqualTo(100006);
                    assertThat(exception.getErrorCode().getHttpStatus()).isEqualTo(409);
                });
    }

    @Test
    void idempotencyRecordExpiresAfter24HoursAndCleanupPhysicallyDeletes() {
        Map<String, Object> request = Map.of("targetUserId", "1001");
        IdempotencyResult<String> first = idempotencyService.execute(
                "TEST_WRITE", "IDEM-KEY-EXP-1", 100L, request, String.class, () -> "first");
        assertThat(first.replay()).isFalse();
        clock.advance(java.time.Duration.ofHours(24).plusMinutes(1));

        IdempotencyResult<String> afterExpire = idempotencyService.execute(
                "TEST_WRITE", "IDEM-KEY-EXP-1", 100L, request, String.class, () -> "recreated");
        assertThat(afterExpire.replay()).isFalse();
        assertThat(afterExpire.data()).isEqualTo("recreated");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM platform_idempotency_record WHERE idempotency_key = ?",
                Integer.class, "IDEM-KEY-EXP-1")).isEqualTo(1);

        idempotencyService.execute(
                "TEST_WRITE", "IDEM-KEY-EXP-2", 100L, request, String.class, () -> "second");
        clock.advance(java.time.Duration.ofHours(25));
        idempotencyService.cleanupExpiredRecords();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM platform_idempotency_record WHERE idempotency_key = ?",
                Integer.class, "IDEM-KEY-EXP-2")).isZero();
    }

    @Test
    void idempotencyConcurrentSameKeyExecutesActionOnlyOnce() throws Exception {
        Map<String, Object> request = Map.of("targetUserId", "1001");
        AtomicInteger actionCalls = new AtomicInteger();
        java.util.concurrent.CountDownLatch startGate = new java.util.concurrent.CountDownLatch(1);
        java.util.concurrent.ExecutorService executor = java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            java.util.concurrent.Callable<IdempotencyResult<String>> task = () -> {
                startGate.await();
                return idempotencyService.execute(
                        "TEST_WRITE", "IDEM-KEY-CONCURRENT-1", 100L, request, String.class,
                        () -> "result-" + actionCalls.incrementAndGet());
            };
            java.util.concurrent.Future<IdempotencyResult<String>> first = executor.submit(task);
            java.util.concurrent.Future<IdempotencyResult<String>> second = executor.submit(task);
            startGate.countDown();
            IdempotencyResult<String> firstResult = first.get(10, java.util.concurrent.TimeUnit.SECONDS);
            IdempotencyResult<String> secondResult = second.get(10, java.util.concurrent.TimeUnit.SECONDS);

            assertThat(actionCalls.get()).isEqualTo(1);
            assertThat(firstResult.data()).isEqualTo("result-1");
            assertThat(secondResult.data()).isEqualTo("result-1");
            assertThat(firstResult.replay() ^ secondResult.replay()).isTrue();
            assertThat(jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM platform_idempotency_record WHERE idempotency_key = ?",
                    Integer.class, "IDEM-KEY-CONCURRENT-1")).isEqualTo(1);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void idempotencyConcurrentSameKeyDifferentPayloadAllowsOneAndRejectsOtherWith409() throws Exception {
        Map<String, Object> firstRequest = Map.of("targetUserId", "1001");
        Map<String, Object> secondRequest = Map.of("targetUserId", "1002");
        AtomicInteger actionCalls = new AtomicInteger();
        java.util.concurrent.CountDownLatch startGate = new java.util.concurrent.CountDownLatch(1);
        java.util.concurrent.ExecutorService executor = java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            java.util.concurrent.Callable<Object> firstTask = () -> {
                startGate.await();
                try {
                    return idempotencyService.execute(
                            "TEST_WRITE", "IDEM-KEY-CONCURRENT-2", 100L, firstRequest, String.class,
                            () -> "first-" + actionCalls.incrementAndGet());
                } catch (BusinessException exception) {
                    return exception;
                }
            };
            java.util.concurrent.Callable<Object> secondTask = () -> {
                startGate.await();
                try {
                    return idempotencyService.execute(
                            "TEST_WRITE", "IDEM-KEY-CONCURRENT-2", 100L, secondRequest, String.class,
                            () -> "second-" + actionCalls.incrementAndGet());
                } catch (BusinessException exception) {
                    return exception;
                }
            };
            java.util.concurrent.Future<Object> first = executor.submit(firstTask);
            java.util.concurrent.Future<Object> second = executor.submit(secondTask);
            startGate.countDown();
            Object firstResult = first.get(10, java.util.concurrent.TimeUnit.SECONDS);
            Object secondResult = second.get(10, java.util.concurrent.TimeUnit.SECONDS);

            assertThat(actionCalls.get()).isEqualTo(1);
            assertThat(java.util.List.of(firstResult, secondResult))
                    .filteredOn(IdempotencyResult.class::isInstance)
                    .hasSize(1);
            assertThat(java.util.List.of(firstResult, secondResult))
                    .filteredOn(BusinessException.class::isInstance)
                    .singleElement()
                    .satisfies(error -> {
                        BusinessException businessException = (BusinessException) error;
                        assertThat(businessException.getErrorCode().getCode()).isEqualTo(100006);
                        assertThat(businessException.getErrorCode().getHttpStatus()).isEqualTo(409);
                    });
            assertThat(jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM platform_idempotency_record WHERE idempotency_key = ?",
                    Integer.class, "IDEM-KEY-CONCURRENT-2")).isEqualTo(1);
        } finally {
            executor.shutdownNow();
        }
    }

    private String loginAndGetToken(String loginAccount, String password) {
        String captchaId = issueCaptchaData().path("captchaId").asText();
        HttpResult result = login(loginAccount, password, captchaId, FIXED_CAPTCHA_CODE);
        assertThat(result.status()).isEqualTo(200);
        return result.body().path("data").path("token").asText();
    }

    private long seedRole(String roleCode) {
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO role_info (role_name, role_code, enable_status, data_scope_type, is_builtin) "
                            + "VALUES (?, ?, 1, 1, 0)",
                    Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, roleCode + "_NAME");
            statement.setString(2, roleCode);
            return statement;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    private long seedMenu(long parentId, String menuName, int menuType, String permissionCode, int enableStatus) {
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO menu_node (parent_id, menu_name, menu_type, permission_code, display_order, "
                            + "enable_status) VALUES (?, ?, ?, ?, 1, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            statement.setLong(1, parentId);
            statement.setString(2, menuName);
            statement.setInt(3, menuType);
            statement.setString(4, permissionCode);
            statement.setInt(5, enableStatus);
            return statement;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    private void assignPermission(long userId, long roleId, long menuId) {
        jdbcTemplate.update("INSERT INTO role_menu (role_id, menu_id) VALUES (?, ?)", roleId, menuId);
        jdbcTemplate.update("INSERT INTO user_role (user_id, role_id) VALUES (?, ?)", userId, roleId);
    }
}
