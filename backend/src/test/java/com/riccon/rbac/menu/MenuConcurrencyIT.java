package com.riccon.rbac.menu;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.riccon.rbac.menu.application.MenuManagementService;
import com.riccon.rbac.menu.application.MenuOperationException;
import com.riccon.rbac.platform.domain.AuthContext;

/**
 * 菜单树结构并发安全性集成测试：验证全量行锁串行化下并发互移不成环、并发重复权限标识/同级名称仅成功一条、
 * 删除上级与新增下级互斥。
 */
class MenuConcurrencyIT extends AbstractMenuIntegrationTest {

    private static final AuthContext OPERATOR = new AuthContext(99L, "admin", "管理员", 1L, "digest");
    private static final String SOURCE_IP = "127.0.0.1";

    @Autowired
    private MenuManagementService menuManagementService;

    @Test
    @Tag("AC-MENU-01-06")
    void concurrentMutualMoveCannotCreateCycle() throws Exception {
        long dirA = insertMenuRow(0L, "目录A", 1, null, 1, 1, nowLocal());
        long dirB = insertMenuRow(0L, "目录B", 1, null, 2, 1, nowLocal());

        Outcome[] outcomes = runConcurrently(
                () -> menuManagementService.updateMenu(
                        OPERATOR, SOURCE_IP, String.valueOf(dirA), String.valueOf(dirB),
                        "目录A", "DIRECTORY", null, 1, "ENABLED", 0, "IDEM-CONC-MOVE-001"),
                () -> menuManagementService.updateMenu(
                        OPERATOR, SOURCE_IP, String.valueOf(dirB), String.valueOf(dirA),
                        "目录B", "DIRECTORY", null, 2, "ENABLED", 0, "IDEM-CONC-MOVE-002"));

        assertThat(outcomes[0].success() ^ outcomes[1].success()).isTrue();
        Throwable failure = outcomes[0].success() ? outcomes[1].error() : outcomes[0].error();
        assertThat(failure).isInstanceOf(MenuOperationException.class);
        assertThat(((MenuOperationException) failure).getCode()).isEqualTo(140009);
        long parentA = activeParentId(dirA);
        long parentB = activeParentId(dirB);
        assertThat((parentA == dirB && parentB == 0L) || (parentB == dirA && parentA == 0L)).isTrue();
    }

    @Test
    @Tag("AC-MENU-01-04")
    @Tag("AC-MENU-01-13")
    void concurrentDuplicatePermissionCodeCreateKeepsSingleActiveNode() throws Exception {
        long parentId = insertMenuRow(0L, "并发目录", 1, null, 1, 1, nowLocal());

        Outcome[] outcomes = runConcurrently(
                () -> menuManagementService.createMenu(
                        OPERATOR, SOURCE_IP, String.valueOf(parentId), "并发菜单甲", "MENU",
                        "sys:conc:perm", 1, "ENABLED", "IDEM-CONC-PERM-001"),
                () -> menuManagementService.createMenu(
                        OPERATOR, SOURCE_IP, String.valueOf(parentId), "并发菜单乙", "MENU",
                        "sys:conc:perm", 2, "ENABLED", "IDEM-CONC-PERM-002"));

        assertThat(outcomes[0].success() ^ outcomes[1].success()).isTrue();
        Throwable failure = outcomes[0].success() ? outcomes[1].error() : outcomes[0].error();
        assertThat(failure).isInstanceOf(MenuOperationException.class);
        assertThat(((MenuOperationException) failure).getCode()).isEqualTo(140002);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM menu_node WHERE permission_code = 'sys:conc:perm' AND is_deleted = 0",
                Integer.class)).isEqualTo(1);
    }

    @Test
    @Tag("AC-MENU-01-04")
    void concurrentDuplicateSiblingNameCreateKeepsSingleActiveNode() throws Exception {
        long parentId = insertMenuRow(0L, "并发目录名", 1, null, 1, 1, nowLocal());

        Outcome[] outcomes = runConcurrently(
                () -> menuManagementService.createMenu(
                        OPERATOR, SOURCE_IP, String.valueOf(parentId), "并发同名", "MENU",
                        "sys:conc:name:1", 1, "ENABLED", "IDEM-CONC-NAME-001"),
                () -> menuManagementService.createMenu(
                        OPERATOR, SOURCE_IP, String.valueOf(parentId), "并发同名", "MENU",
                        "sys:conc:name:2", 2, "ENABLED", "IDEM-CONC-NAME-002"));

        assertThat(outcomes[0].success() ^ outcomes[1].success()).isTrue();
        Throwable failure = outcomes[0].success() ? outcomes[1].error() : outcomes[0].error();
        assertThat(failure).isInstanceOf(MenuOperationException.class);
        assertThat(((MenuOperationException) failure).getCode()).isEqualTo(140003);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM menu_node WHERE parent_id = ? AND menu_name = '并发同名' AND is_deleted = 0",
                Integer.class,
                parentId)).isEqualTo(1);
    }

    @Test
    @Tag("AC-MENU-01-09")
    void concurrentDeleteParentAndCreateChildAreMutuallyExclusive() throws Exception {
        long parentId = insertMenuRow(0L, "并发删除目录", 1, null, 1, 1, nowLocal());

        Outcome[] outcomes = runConcurrently(
                () -> menuManagementService.deleteMenu(
                        OPERATOR, SOURCE_IP, String.valueOf(parentId), "0", "IDEM-CONC-DEL-001"),
                () -> menuManagementService.createMenu(
                        OPERATOR, SOURCE_IP, String.valueOf(parentId), "并发下级菜单", "MENU",
                        "sys:conc:child", 1, "ENABLED", "IDEM-CONC-CRE-001"));

        assertThat(outcomes[0].success() ^ outcomes[1].success())
                .as("删除结果=%s，新增结果=%s", describe(outcomes[0]), describe(outcomes[1]))
                .isTrue();
        Throwable failure = outcomes[0].success() ? outcomes[1].error() : outcomes[0].error();
        assertThat(failure).isInstanceOf(MenuOperationException.class);
        assertThat(((MenuOperationException) failure).getCode()).isIn(140005, 140010);
        Integer activeChildren = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM menu_node WHERE parent_id = ? AND is_deleted = 0", Integer.class, parentId);
        Integer activeParent = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM menu_node WHERE id = ? AND is_deleted = 0", Integer.class, parentId);
        if (outcomes[0].success()) {
            assertThat(activeParent).isZero();
            assertThat(activeChildren).isZero();
        } else {
            assertThat(activeParent).isEqualTo(1);
            assertThat(activeChildren).isEqualTo(1);
        }
    }

    private long activeParentId(long menuId) {
        Long parentId = jdbcTemplate.queryForObject(
                "SELECT parent_id FROM menu_node WHERE id = ? AND is_deleted = 0", Long.class, menuId);
        return parentId == null ? -1L : parentId;
    }

    private Outcome[] runConcurrently(Callable<Object> first, Callable<Object> second) throws Exception {
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = new ThreadPoolExecutor(
                2, 2, 0L, TimeUnit.SECONDS, new LinkedBlockingQueue<>(2),
                runnable -> new Thread(runnable, "menu-concurrency-test"),
                new ThreadPoolExecutor.AbortPolicy());
        try {
            Future<Outcome> firstFuture = executor.submit(() -> executeTask(first, ready, start));
            Future<Outcome> secondFuture = executor.submit(() -> executeTask(second, ready, start));
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            return new Outcome[] {
                    firstFuture.get(20, TimeUnit.SECONDS),
                    secondFuture.get(20, TimeUnit.SECONDS)
            };
        } finally {
            executor.shutdownNow();
            executor.awaitTermination(10, TimeUnit.SECONDS);
        }
    }

    private String describe(Outcome outcome) {
        if (outcome.success()) {
            return "success";
        }
        return outcome.error() == null ? "unknown" : outcome.error().toString();
    }

    private Outcome executeTask(Callable<Object> action, CountDownLatch ready, CountDownLatch start) {
        ready.countDown();
        try {
            if (!start.await(5, TimeUnit.SECONDS)) {
                return new Outcome(false, null, new IllegalStateException("并发测试启动超时"));
            }
            return new Outcome(true, action.call(), null);
        } catch (Throwable throwable) {
            return new Outcome(false, null, throwable);
        }
    }

    private record Outcome(boolean success, Object value, Throwable error) {
    }
}
