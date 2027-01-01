package com.riccon.rbac.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.reset;

import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import com.riccon.rbac.auth.domain.TokenDigest;
import com.riccon.rbac.auth.infra.ActiveSessionRedisStore;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * 会话失效后 Redis 活跃索引清理失败故障注入测试：验证共享 3 轮重试、总窗口约束、ERROR/P1 告警、
 * 单条/批量待补偿标记与失效复核。
 */
@ExtendWith(OutputCaptureExtension.class)
class AuthSessionFaultIT extends AbstractAuthSessionIntegrationTest {

    @MockitoSpyBean
    private ActiveSessionRedisStore activeSessionRedisStore;

    private Set<String> failDigests;
    private Map<String, AtomicInteger> attemptsByDigest;

    @BeforeEach
    void resetFaults() {
        reset(activeSessionRedisStore);
        failDigests = ConcurrentHashMap.newKeySet();
        attemptsByDigest = new ConcurrentHashMap<>();
        doAnswer(invocation -> {
            String argument = invocation.getArgument(0, String.class);
            if (failDigests.contains(argument)) {
                attemptsByDigest.computeIfAbsent(argument, key -> new AtomicInteger()).incrementAndGet();
                throw new BusinessException(ApiErrorCode.COMMON_SERVICE_BUSY);
            }
            return invocation.callRealMethod();
        }).when(activeSessionRedisStore).delete(anyString());
    }

    @Test
    @Tag("AC-AUTH-01-15")
    void redisCleanupFailureAfterLogoutMarksPendingAndRejectsToken(CapturedOutput output) {
        String password = newTestPassword();
        long userId = seedEnabledUser("zhangsan", "张三", password);
        String token = loginAndGetToken("zhangsan", password);
        String digest = TokenDigest.sha256Hex(token);
        failDigests.add(digest);

        HttpResult logout = postJson("/v1/auth/logout", null, token, null);

        assertThat(logout.status()).isEqualTo(200);
        assertThat(logout.body().path("code").asInt()).isZero();
        assertThat(logout.body().path("data").isNull()).isTrue();
        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT session_status, invalid_time, is_redis_cleanup_pending FROM auth_session "
                        + "WHERE user_id = ?", userId);
        assertThat(((Number) row.get("session_status")).intValue()).isEqualTo(3);
        assertThat(row.get("invalid_time")).isNotNull();
        assertThat(((Number) row.get("is_redis_cleanup_pending")).intValue()).isEqualTo(1);
        assertThat(deleteAttempts(digest)).isEqualTo(3);
        assertThat(redisTemplate.hasKey("rbac:auth:session:" + digest)).isTrue();
        HttpResult afterLogout = getJson("/v1/auth/session", token, null);
        assertThat(afterLogout.status()).isEqualTo(401);
        assertThat(afterLogout.body().path("code").asInt()).isEqualTo(100002);
        assertThat(output.getAll()).contains("P1-ALERT").doesNotContain(token).doesNotContain(digest);
    }

    @Test
    @Tag("AC-AUTH-01-17")
    void redisCleanupFailureAfterForceOfflineMarksPendingAndKeepsCommittedLogs(CapturedOutput output) {
        String adminPassword = newTestPassword();
        long adminId = seedEnabledUser("admin", "管理员A", adminPassword);
        grantPermissions(adminId, "ROLE_FAULT_FORCE", "sys:session:force-logout");
        String targetPassword = newTestPassword();
        long targetId = seedEnabledUser("zhangsan", "张三", targetPassword);
        String targetToken = loginAndGetToken("zhangsan", targetPassword);
        String adminToken = loginAndGetToken("admin", adminPassword);
        String digest = TokenDigest.sha256Hex(targetToken);
        failDigests.add(digest);

        HttpResult result = postJsonWithHeaders(
                "/v1/auth/force-offline",
                Map.of("userId", String.valueOf(targetId)),
                adminToken,
                Map.of("Idempotency-Key", "IDEM-FO-FAULT-001"));

        assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().path("code").asInt()).isZero();
        assertThat(result.body().path("data").path("invalidatedSessionCount").asInt()).isEqualTo(1);
        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT session_status, invalid_time, is_redis_cleanup_pending FROM auth_session "
                        + "WHERE user_id = ?", targetId);
        assertThat(((Number) row.get("session_status")).intValue()).isEqualTo(4);
        assertThat(row.get("invalid_time")).isNotNull();
        assertThat(((Number) row.get("is_redis_cleanup_pending")).intValue()).isEqualTo(1);
        assertThat(deleteAttempts(digest)).isEqualTo(3);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_login_log WHERE event_type = 4", Integer.class)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_operation_log WHERE operation_type = 10", Integer.class)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM platform_idempotency_record WHERE idempotency_key = ?",
                Integer.class, "IDEM-FO-FAULT-001")).isEqualTo(1);
        HttpResult afterForceOffline = getJson("/v1/auth/session", targetToken, null);
        assertThat(afterForceOffline.status()).isEqualTo(401);
        assertThat(afterForceOffline.body().path("code").asInt()).isEqualTo(100002);
        assertThat(output.getAll()).contains("P1-ALERT").doesNotContain(targetToken).doesNotContain(digest);
    }

    @Test
    @Tag("AC-AUTH-01-17")
    void redisCleanupFailureAfterForceOfflineWithMultipleSessionsUsesSharedWindowAndBatchPending(
            CapturedOutput output) {
        String adminPassword = newTestPassword();
        long adminId = seedEnabledUser("admin", "管理员A", adminPassword);
        grantPermissions(adminId, "ROLE_FAULT_MULTI", "sys:session:force-logout");
        String targetPassword = newTestPassword();
        long targetId = seedEnabledUser("zhangsan", "张三", targetPassword);
        String token1 = loginAndGetToken("zhangsan", targetPassword);
        String token2 = loginAndGetTokenAt("zhangsan", targetPassword, Duration.ofMinutes(1));
        String adminToken = loginAndGetTokenAt("admin", adminPassword, Duration.ofMinutes(1));
        String digest1 = TokenDigest.sha256Hex(token1);
        String digest2 = TokenDigest.sha256Hex(token2);
        failDigests.add(digest1);
        failDigests.add(digest2);
        long startedAt = System.nanoTime();

        HttpResult result = postJsonWithHeaders(
                "/v1/auth/force-offline",
                Map.of("userId", String.valueOf(targetId)),
                adminToken,
                Map.of("Idempotency-Key", "IDEM-FO-FAULT-MULTI-001"));
        long elapsedMillis = (System.nanoTime() - startedAt) / 1_000_000L;

        assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().path("code").asInt()).isZero();
        assertThat(result.body().path("data").path("invalidatedSessionCount").asInt()).isEqualTo(2);
        assertThat(elapsedMillis).isLessThan(10_000L);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM auth_session WHERE user_id = ? AND session_status = 4 "
                        + "AND is_redis_cleanup_pending = 1",
                Integer.class, targetId)).isEqualTo(2);
        assertThat(deleteAttempts(digest1)).isEqualTo(3);
        assertThat(deleteAttempts(digest2)).isEqualTo(3);
        assertThat(getJson("/v1/auth/session", token1, null).status()).isEqualTo(401);
        assertThat(getJson("/v1/auth/session", token2, null).status()).isEqualTo(401);
        assertThat(output.getAll())
                .contains("P1-ALERT")
                .doesNotContain(token1, token2, digest1, digest2);
    }

    private int deleteAttempts(String digest) {
        AtomicInteger attempts = attemptsByDigest.get(digest);
        return attempts == null ? 0 : attempts.get();
    }
}
