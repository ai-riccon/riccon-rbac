package com.riccon.rbac.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * 按用户强制下线请求参数与目标状态集成测试：覆盖非法目标标识 100001 与目标不存在/不在线 100004。
 */
class AuthSessionForceOfflineValidationIT extends AbstractAuthSessionIntegrationTest {

    @Test
    @Tag("AC-AUTH-01-17")
    void invalidTargetUserIdReturns400With100001AndNoLogs() {
        String adminPassword = newTestPassword();
        long adminId = seedEnabledUser("admin", "管理员A", adminPassword);
        grantPermissions(adminId, "ROLE_FORCE_VALIDATION", "sys:session:force-logout");
        String adminToken = loginAndGetToken("admin", adminPassword);

        HttpResult nonNumeric = forceOffline(adminToken, "IDEM-VALID-001", "abc");
        HttpResult blank = forceOffline(adminToken, "IDEM-VALID-002", " ");
        HttpResult tooLong = forceOffline(adminToken, "IDEM-VALID-003", "1".repeat(65));

        for (HttpResult result : new HttpResult[] {nonNumeric, blank, tooLong}) {
            assertThat(result.status()).isEqualTo(400);
            assertThat(result.body().path("code").asInt()).isEqualTo(100001);
            assertThat(result.body().path("message").asText()).isEqualTo("请求参数不合法");
            assertThat(result.body().path("data").isNull()).isTrue();
        }
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_login_log WHERE event_type = 4", Integer.class)).isZero();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_operation_log WHERE operation_type = 10", Integer.class)).isZero();
    }

    @Test
    @Tag("AC-AUTH-01-17")
    void unknownOrOfflineTargetReturns404With100004() {
        String adminPassword = newTestPassword();
        long adminId = seedEnabledUser("admin", "管理员A", adminPassword);
        grantPermissions(adminId, "ROLE_FORCE_NOT_FOUND", "sys:session:force-logout");
        String adminToken = loginAndGetToken("admin", adminPassword);
        long lisiId = seedEnabledUser("lisi", "李四", newTestPassword());

        HttpResult unknown = forceOffline(adminToken, "IDEM-VALID-004", "999999");
        HttpResult offline = forceOffline(adminToken, "IDEM-VALID-005", String.valueOf(lisiId));

        assertThat(unknown.status()).isEqualTo(404);
        assertThat(unknown.body().path("code").asInt()).isEqualTo(100004);
        assertThat(unknown.body().path("data").isNull()).isTrue();
        assertThat(offline.status()).isEqualTo(404);
        assertThat(offline.body().path("code").asInt()).isEqualTo(100004);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_login_log WHERE event_type = 4", Integer.class)).isZero();
    }

    private HttpResult forceOffline(String adminToken, String idempotencyKey, String targetUserId) {
        return postJsonWithHeaders(
                "/v1/auth/force-offline",
                Map.of("userId", targetUserId),
                adminToken,
                Map.of("Idempotency-Key", idempotencyKey));
    }
}
