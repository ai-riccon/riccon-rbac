package com.riccon.rbac.dept;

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

import com.riccon.rbac.dept.api.DeptRootApi;
import com.riccon.rbac.dept.api.DeptRootInfo;
import com.riccon.rbac.dept.application.DeptManagementService;
import com.riccon.rbac.dept.application.DeptOperationException;
import com.riccon.rbac.platform.domain.AuthContext;

/**
 * 部门树结构并发安全性集成测试：验证根部门行锁串行化下并发移动不成环、删除上级与新增下级互斥、
 * 并发根部门确保幂等仅创建一条根部门记录。
 */
class DeptConcurrencyIT extends AbstractDeptIntegrationTest {

    private static final AuthContext OPERATOR = new AuthContext(99L, "admin", "管理员", 1L, "digest");
    private static final String SOURCE_IP = "127.0.0.1";

    @Autowired
    private DeptManagementService deptManagementService;

    @Autowired
    private DeptRootApi deptRootApi;

    @Test
    @Tag("AC-DEPT-01-05")
    void concurrentMutualMoveCannotCreateCycle() throws Exception {
        long deptA = insertDeptRow(1L, "部门A", 1, "", false, nowLocal());
        long deptB = insertDeptRow(1L, "部门B", 2, "", false, nowLocal());

        Outcome[] outcomes = runConcurrently(
                () -> deptManagementService.updateDept(
                        OPERATOR, SOURCE_IP, String.valueOf(deptA), String.valueOf(deptB),
                        "部门A", 1, "", 0, "IDEM-CONC-MOVE-001"),
                () -> deptManagementService.updateDept(
                        OPERATOR, SOURCE_IP, String.valueOf(deptB), String.valueOf(deptA),
                        "部门B", 2, "", 0, "IDEM-CONC-MOVE-002"));

        assertThat(outcomes[0].success() ^ outcomes[1].success()).isTrue();
        Throwable failure = outcomes[0].success() ? outcomes[1].error() : outcomes[0].error();
        assertThat(failure).isInstanceOf(DeptOperationException.class);
        assertThat(((DeptOperationException) failure).getCode()).isEqualTo(150009);
        long parentA = activeParentId(deptA);
        long parentB = activeParentId(deptB);
        assertThat((parentA == deptB && parentB == 1L) || (parentB == deptA && parentA == 1L)).isTrue();
    }

    @Test
    @Tag("AC-DEPT-01-08")
    void concurrentDeleteParentAndCreateChildAreMutuallyExclusive() throws Exception {
        long deptA = insertDeptRow(1L, "部门A", 1, "", false, nowLocal());

        Outcome[] outcomes = runConcurrently(
                () -> deptManagementService.deleteDept(
                        OPERATOR, SOURCE_IP, String.valueOf(deptA), "0", "IDEM-CONC-DEL-001"),
                () -> deptManagementService.createDept(
                        OPERATOR, SOURCE_IP, String.valueOf(deptA), "下级部门", 1, "", "IDEM-CONC-CRE-001"));

        assertThat(outcomes[0].success() ^ outcomes[1].success())
                .as("删除结果=%s，新增结果=%s", describe(outcomes[0]), describe(outcomes[1]))
                .isTrue();
        Throwable failure = outcomes[0].success() ? outcomes[1].error() : outcomes[0].error();
        assertThat(failure).isInstanceOf(DeptOperationException.class);
        assertThat(((DeptOperationException) failure).getCode()).isIn(150002, 150006);
        Integer activeChildCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM dept_node WHERE parent_id = ? AND is_deleted = 0", Integer.class, deptA);
        Integer activeParentCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM dept_node WHERE id = ? AND is_deleted = 0", Integer.class, deptA);
        if (outcomes[0].success()) {
            assertThat(activeParentCount).isZero();
            assertThat(activeChildCount).isZero();
        } else {
            assertThat(activeParentCount).isEqualTo(1);
            assertThat(activeChildCount).isEqualTo(1);
        }
    }

    @Test
    @Tag("AC-DEPT-01-01")
    void concurrentEnsureRootDepartmentCreatesSingleRootAndBothCallsSucceed() throws Exception {
        jdbcTemplate.update("DELETE FROM dept_node");

        Outcome[] outcomes = runConcurrently(
                () -> deptRootApi.ensureRootDepartment("根部门"),
                () -> deptRootApi.ensureRootDepartment("根部门"));

        assertThat(outcomes[0].success()).isTrue();
        assertThat(outcomes[1].success()).isTrue();
        DeptRootInfo first = (DeptRootInfo) outcomes[0].value();
        DeptRootInfo second = (DeptRootInfo) outcomes[1].value();
        assertThat(first.deptId()).isEqualTo(second.deptId());
        assertThat(first.created() ^ second.created()).isTrue();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM dept_node WHERE is_deleted = 0 AND is_root = 1", Integer.class)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM dept_node", Integer.class)).isEqualTo(1);
    }

    private long activeParentId(long deptId) {
        Long parentId = jdbcTemplate.queryForObject(
                "SELECT parent_id FROM dept_node WHERE id = ? AND is_deleted = 0", Long.class, deptId);
        return parentId == null ? -1L : parentId;
    }

    private Outcome[] runConcurrently(Callable<Object> first, Callable<Object> second) throws Exception {
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = new ThreadPoolExecutor(
                2, 2, 0L, TimeUnit.SECONDS, new LinkedBlockingQueue<>(2),
                runnable -> new Thread(runnable, "dept-concurrency-test"),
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
