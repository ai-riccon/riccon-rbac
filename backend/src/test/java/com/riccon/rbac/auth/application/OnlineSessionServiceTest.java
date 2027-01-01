package com.riccon.rbac.auth.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.riccon.rbac.auth.application.AuthTestDoubles.InMemorySecurityPolicyRepository;
import com.riccon.rbac.auth.application.AuthTestDoubles.InMemoryUserQueryApi;
import com.riccon.rbac.auth.domain.SessionCacheValue;
import com.riccon.rbac.platform.MutableClock;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * 在线会话列表查询服务纯内存单元测试。
 */
class OnlineSessionServiceTest {

    private static final Instant BASE_INSTANT = Instant.parse("2027-01-01T02:00:00Z");
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private MutableClock clock;
    private InMemoryActiveSessionStore activeSessionStore;
    private InMemoryUserQueryApi userQueryApi;
    private OnlineSessionService service;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(BASE_INSTANT, ZONE);
        activeSessionStore = new InMemoryActiveSessionStore();
        userQueryApi = new InMemoryUserQueryApi();
        userQueryApi.addUser(10L, "zhangsan", "张三", 1);
        userQueryApi.addUser(11L, "lisi", "李四", 1);
        userQueryApi.addUser(12L, "wangwu", "王五", 1);
        service = new OnlineSessionService(
                activeSessionStore,
                userQueryApi,
                new SecurityPolicyProvider(new InMemorySecurityPolicyRepository()),
                clock);
    }

    @Test
    void listSortsByLoginTimeDescThenUserIdAscAndMasksLoginAccount() {
        long now = clock.millis();
        seed("d1", 11L, now - 60_000, "10.0.0.2");
        seed("d2", 10L, now - 120_000, "10.0.0.1");
        seed("d3", 12L, now - 60_000, "10.0.0.3");

        OnlineSessionPageView page = service.listOnlineSessions(null, null, 1, 20);

        assertThat(page.total()).isEqualTo(3);
        assertThat(page.list()).extracting(OnlineSessionItemView::userId)
                .containsExactly("11", "12", "10");
        assertThat(page.list()).extracting(OnlineSessionItemView::loginAccount)
                .containsExactly("l***i", "w***u", "z***n");
    }

    @Test
    void listFiltersByRawLoginAccountContainsAndExactSourceIpThenPaginates() {
        long now = clock.millis();
        seed("d1", 10L, now - 300_000, "10.0.0.1");
        seed("d2", 11L, now - 240_000, "10.0.0.2");
        seed("d3", 12L, now - 180_000, "10.0.0.1");

        OnlineSessionPageView byAccount = service.listOnlineSessions("zhang", null, 1, 20);
        OnlineSessionPageView byBoth = service.listOnlineSessions("lis", "10.0.0.2", 1, 20);
        OnlineSessionPageView secondPage = service.listOnlineSessions(null, null, 2, 2);

        assertThat(byAccount.total()).isEqualTo(1);
        assertThat(byAccount.list().get(0).loginAccount()).isEqualTo("z***n");
        assertThat(byBoth.total()).isEqualTo(1);
        assertThat(byBoth.list().get(0).userId()).isEqualTo("11");
        assertThat(secondPage.total()).isEqualTo(3);
        assertThat(secondPage.list()).hasSize(1);
        assertThat(secondPage.list().get(0).userId()).isEqualTo("10");
    }

    @Test
    void listSkipsExpiredOrDisabledOrDeletedSessions() {
        long now = clock.millis();
        seed("d1", 10L, now - 31 * 60_000, "10.0.0.1");
        seedWithAbsoluteExpire("d2", 11L, now - 60_000, "10.0.0.2", now - 1);
        userQueryApi.addUser(12L, "wangwu", "王五", 2);
        seed("d3", 12L, now - 60_000, "10.0.0.3");

        OnlineSessionPageView page = service.listOnlineSessions(null, null, 1, 20);

        assertThat(page.total()).isZero();
        assertThat(page.list()).isEmpty();
    }

    @Test
    void listRejectsInvalidFiltersAndPagination() {
        assertInvalidParam(() -> service.listOnlineSessions("x".repeat(65), null, 1, 20));
        assertInvalidParam(() -> service.listOnlineSessions(null, "y".repeat(65), 1, 20));
        assertInvalidParam(() -> service.listOnlineSessions(null, null, 0, 20));
        assertInvalidParam(() -> service.listOnlineSessions(null, null, 1, 201));
        assertInvalidParam(() -> service.listOnlineSessions(null, null, 502, 20));
    }

    @Test
    void listPropagatesRedisFailureAs100007() {
        activeSessionStore.setFailOnFind(true);

        assertThatThrownBy(() -> service.listOnlineSessions(null, null, 1, 20))
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.getErrorCode()).isEqualTo(ApiErrorCode.COMMON_SERVICE_BUSY));
    }

    private void assertInvalidParam(org.assertj.core.api.ThrowableAssert.ThrowingCallable action) {
        assertThatThrownBy(action).isInstanceOfSatisfying(BusinessException.class, exception ->
                assertThat(exception.getErrorCode()).isEqualTo(ApiErrorCode.COMMON_INVALID_PARAM));
    }

    private void seed(String digest, long userId, long lastActiveMillis, String sourceIp) {
        seedWithAbsoluteExpire(digest, userId, lastActiveMillis, sourceIp, clock.millis() + 7 * 3_600_000L);
    }

    private void seedWithAbsoluteExpire(
            String digest, long userId, long lastActiveMillis, String sourceIp, long absoluteExpireMillis) {
        activeSessionStore.save(
                digest,
                new SessionCacheValue(
                        userId,
                        lastActiveMillis - 60_000,
                        lastActiveMillis,
                        sourceIp,
                        absoluteExpireMillis),
                1800L);
    }
}
