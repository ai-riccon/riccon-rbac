package com.riccon.rbac.dept;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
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
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

import com.riccon.rbac.dept.api.DeptRootApi;
import com.riccon.rbac.dept.api.DeptRootInfo;
import com.riccon.rbac.dept.application.DeptRootService;
import com.riccon.rbac.dept.domain.DeptNode;
import com.riccon.rbac.dept.domain.DeptNodeRepository;

/**
 * BUG-RBAC-001 回归复现测试：并发确保根部门在高频唯一键竞争下不得因 MySQL 死锁导致任一调用失败，
 * 且每轮必须只创建一条未删除根部门记录（IF-DEPT-06 幂等确保）。
 */
class DeptRootConcurrencyIT extends AbstractDeptIntegrationTest {

    private static final int CONCURRENT_ROUNDS = 20;

    @Autowired
    private DeptRootApi deptRootApi;

    @Test
    @Tag("AC-DEPT-01-01")
    void concurrentEnsureRootAlwaysCreatesSingleRootWithBothCallsSucceed() throws Exception {
        for (int round = 1; round <= CONCURRENT_ROUNDS; round++) {
            jdbcTemplate.update("DELETE FROM dept_node");

            Outcome[] outcomes = runConcurrently(
                    () -> deptRootApi.ensureRootDepartment("根部门"),
                    () -> deptRootApi.ensureRootDepartment("根部门"));

            assertThat(outcomes[0].success())
                    .as("第 %d 轮第一次调用结果=%s", round, describe(outcomes[0]))
                    .isTrue();
            assertThat(outcomes[1].success())
                    .as("第 %d 轮第二次调用结果=%s", round, describe(outcomes[1]))
                    .isTrue();
            DeptRootInfo first = (DeptRootInfo) outcomes[0].value();
            DeptRootInfo second = (DeptRootInfo) outcomes[1].value();
            assertThat(first.deptId()).isEqualTo(second.deptId());
            assertThat(first.created() ^ second.created()).isTrue();
            assertThat(first.version()).isZero();
            assertThat(second.version()).isZero();
            assertThat(jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM dept_node WHERE is_deleted = 0 AND is_root = 1", Integer.class))
                    .isEqualTo(1);
            assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM dept_node", Integer.class)).isEqualTo(1);
        }
    }

    @Test
    @Tag("AC-DEPT-01-01")
    void duplicateKeyRaceReturnsExistingRootIdempotently() {
        DeptNodeRepository repository = mock(DeptNodeRepository.class);
        when(repository.findRoot()).thenReturn(Optional.empty());
        when(repository.insert(any(DeptNode.class))).thenThrow(new DuplicateKeyException("duplicate root"));
        LocalDateTime now = LocalDateTime.of(2027, 1, 2, 0, 0);
        when(repository.lockRootForUpdate())
                .thenReturn(Optional.of(new DeptNode(7L, 0L, "根部门", 1, "", true, 0, now)));

        DeptRootInfo info = newServiceWith(repository).ensureRootDepartment("根部门");

        assertThat(info.deptId()).isEqualTo(7L);
        assertThat(info.deptName()).isEqualTo("根部门");
        assertThat(info.version()).isZero();
        assertThat(info.created()).isFalse();
        verify(repository, times(1)).insert(any(DeptNode.class));
        verify(repository, times(1)).lockRootForUpdate();
    }

    @Test
    @Tag("AC-DEPT-01-01")
    void duplicateKeyRetryExhaustionThrowsOriginalAfterFiveAttempts() {
        DeptNodeRepository repository = mock(DeptNodeRepository.class);
        when(repository.findRoot()).thenReturn(Optional.empty());
        when(repository.insert(any(DeptNode.class))).thenThrow(new DuplicateKeyException("duplicate root"));
        when(repository.lockRootForUpdate()).thenReturn(Optional.empty());

        assertThatThrownBy(() -> newServiceWith(repository).ensureRootDepartment("根部门"))
                .isInstanceOf(DuplicateKeyException.class)
                .hasMessageContaining("duplicate root");

        verify(repository, times(5)).findRoot();
        verify(repository, times(5)).insert(any(DeptNode.class));
        verify(repository, times(5)).lockRootForUpdate();
    }

    @Test
    @Tag("AC-DEPT-01-01")
    void pessimisticLockRetryExhaustionThrowsOriginalAfterFiveAttempts() {
        DeptNodeRepository repository = mock(DeptNodeRepository.class);
        when(repository.findRoot()).thenReturn(Optional.empty());
        when(repository.insert(any(DeptNode.class)))
                .thenThrow(new PessimisticLockingFailureException("deadlock"));

        assertThatThrownBy(() -> newServiceWith(repository).ensureRootDepartment("根部门"))
                .isInstanceOf(PessimisticLockingFailureException.class)
                .hasMessageContaining("deadlock");

        verify(repository, times(5)).findRoot();
        verify(repository, times(5)).insert(any(DeptNode.class));
    }

    @Test
    @Tag("AC-DEPT-01-01")
    void interruptedRetryRestoresInterruptFlagAndThrowsOriginal() {
        DeptNodeRepository repository = mock(DeptNodeRepository.class);
        when(repository.findRoot()).thenReturn(Optional.empty());
        when(repository.insert(any(DeptNode.class)))
                .thenThrow(new PessimisticLockingFailureException("deadlock"));
        DeptRootService service = newServiceWith(repository);

        Thread.currentThread().interrupt();
        try {
            assertThatThrownBy(() -> service.ensureRootDepartment("根部门"))
                    .isInstanceOf(PessimisticLockingFailureException.class)
                    .hasMessageContaining("deadlock");
            assertThat(Thread.currentThread().isInterrupted()).isTrue();
        } finally {
            Thread.interrupted();
        }
        verify(repository, times(1)).findRoot();
        verify(repository, times(1)).insert(any(DeptNode.class));
    }

    private DeptRootService newServiceWith(DeptNodeRepository repository) {
        Clock fixedClock = Clock.fixed(Instant.parse("2027-01-02T00:00:00Z"), ZoneOffset.UTC);
        PlatformTransactionManager transactionManager = new PlatformTransactionManager() {
            @Override
            public TransactionStatus getTransaction(TransactionDefinition definition) {
                return new SimpleTransactionStatus();
            }

            @Override
            public void commit(TransactionStatus status) {
                // 单元测试桩：直接提交，无持久化副作用。
            }

            @Override
            public void rollback(TransactionStatus status) {
                // 单元测试桩：由服务异常路径触发，无持久化副作用。
            }
        };
        return new DeptRootService(repository, fixedClock, transactionManager);
    }

    private Outcome[] runConcurrently(Callable<Object> first, Callable<Object> second) throws Exception {
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = new ThreadPoolExecutor(
                2, 2, 0L, TimeUnit.SECONDS, new LinkedBlockingQueue<>(2),
                runnable -> new Thread(runnable, "dept-root-concurrency-test"),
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

    private String describe(Outcome outcome) {
        return outcome.success()
                ? String.valueOf(outcome.value())
                : (outcome.error() == null ? "unknown" : outcome.error().toString());
    }

    private record Outcome(boolean success, Object value, Throwable error) {
    }
}
