package com.riccon.rbac.role;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * 角色写操作并发集成测试：验证同版本并发写仅一个成功、重复编码/名称并发创建受唯一索引保护。
 */
class RoleConcurrencyIT extends AbstractRoleIntegrationTest {

    @Test
    @Tag("AC-ROLE-01-02")
    void concurrentAssignMenusSameVersionOnlyOneSucceeds() throws Exception {
        String admin1 = loginWithPermissions("role_conc_1", PERMISSION_ASSIGN);
        String admin2 = loginWithPermissions("role_conc_2", PERMISSION_ASSIGN);
        long roleId = seedRole("并发授权", "CONCURRENT_ASSIGN", 1, 4, 0);
        long menu1 = seedMenuRow(0L, "并发菜单1", 2, "sys:conc:m1", 1);
        long menu2 = seedMenuRow(0L, "并发菜单2", 2, "sys:conc:m2", 1);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Callable<HttpResult> task1 = () -> {
                start.await();
                return assignMenus(admin1, String.valueOf(roleId),
                        body("menuIds", List.of(String.valueOf(menu1)), "version", 0), "IDEM-CONC-ASSIGN-1");
            };
            Callable<HttpResult> task2 = () -> {
                start.await();
                return assignMenus(admin2, String.valueOf(roleId),
                        body("menuIds", List.of(String.valueOf(menu2)), "version", 0), "IDEM-CONC-ASSIGN-2");
            };
            Future<HttpResult> first = executor.submit(task1);
            Future<HttpResult> second = executor.submit(task2);
            start.countDown();
            HttpResult r1 = first.get(15, TimeUnit.SECONDS);
            HttpResult r2 = second.get(15, TimeUnit.SECONDS);

            List<HttpResult> results = List.of(r1, r2);
            assertThat(results.stream().filter(r -> r.status() == 200).count()).isEqualTo(1);
            HttpResult conflict = results.stream().filter(r -> r.status() != 200).findFirst().orElseThrow();
            assertApiError(conflict, 409, 100005, "资源状态冲突");
            MapRow row = jdbcTemplate.queryForObject(
                    "SELECT version FROM role_info WHERE id = ?",
                    (rs, rowNum) -> new MapRow(rs.getInt("version")), roleId);
            assertThat(row.version()).isEqualTo(1);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    @Tag("AC-ROLE-01-03")
    void concurrentCreateSameCodeOnlyOneSucceeds() throws Exception {
        String admin1 = loginWithPermissions("role_conc_create_1", PERMISSION_CREATE);
        String admin2 = loginWithPermissions("role_conc_create_2", PERMISSION_CREATE);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Callable<HttpResult> task1 = () -> {
                start.await();
                return createRole(admin1, createBody("并发角色1", "CONCURRENT_CREATE"),
                        "IDEM-CONC-CREATE-1");
            };
            Callable<HttpResult> task2 = () -> {
                start.await();
                return createRole(admin2, createBody("并发角色2", "CONCURRENT_CREATE"),
                        "IDEM-CONC-CREATE-2");
            };
            Future<HttpResult> first = executor.submit(task1);
            Future<HttpResult> second = executor.submit(task2);
            start.countDown();
            HttpResult r1 = first.get(15, TimeUnit.SECONDS);
            HttpResult r2 = second.get(15, TimeUnit.SECONDS);

            List<HttpResult> results = List.of(r1, r2);
            assertThat(results.stream().filter(r -> r.status() == 200).count()).isEqualTo(1);
            HttpResult conflict = results.stream().filter(r -> r.status() != 200).findFirst().orElseThrow();
            assertThat(conflict.status()).isEqualTo(409);
            assertThat(conflict.body().path("code").asInt()).isEqualTo(130002);
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM role_info WHERE role_code = ? AND is_deleted = 0",
                    Integer.class, "CONCURRENT_CREATE");
            assertThat(count).isEqualTo(1);
        } finally {
            executor.shutdownNow();
        }
    }

    private record MapRow(int version) {
    }
}
