package com.riccon.rbac.platform.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;

import com.riccon.rbac.platform.MutableClock;
import com.riccon.rbac.platform.config.PlatformProperties;
import com.riccon.rbac.platform.domain.BusinessException;
import com.riccon.rbac.platform.domain.IdempotencyRecord;
import com.riccon.rbac.platform.domain.IdempotencyRecordRepository;

import tools.jackson.databind.ObjectMapper;

/**
 * 幂等记录服务纯内存单元测试，覆盖重放、冲突、过期清理与并发串行化。
 */
class IdempotencyServiceTest {

    private static final Instant BASE_INSTANT = Instant.parse("2027-01-01T02:00:00Z");
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private MutableClock clock;
    private InMemoryIdempotencyRepository repository;
    private IdempotencyService service;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(BASE_INSTANT, ZONE);
        repository = new InMemoryIdempotencyRepository();
        PlatformProperties properties = new PlatformProperties();
        properties.setIdempotencyHmacSecret("unit-test-hmac-secret");
        service = new IdempotencyService(
                repository,
                properties,
                new ObjectMapper(),
                clock,
                new NoOpTransactionManager());
    }

    @Test
    void sameUserSamePayloadReplaysFirstResponseWithoutExecutingActionAgain() {
        AtomicInteger calls = new AtomicInteger();
        Map<String, Object> payload = Map.of("targetUserId", "1001", "reason", "test");

        IdempotencyResult<String> first = service.execute(
                "TEST_WRITE", "IDEM-KEY-0001", 100L, payload, String.class,
                () -> "created-" + calls.incrementAndGet());
        IdempotencyResult<String> second = service.execute(
                "TEST_WRITE", "IDEM-KEY-0001", 100L, payload, String.class,
                () -> "created-" + calls.incrementAndGet());

        assertThat(first.replay()).isFalse();
        assertThat(first.data()).isEqualTo("created-1");
        assertThat(second.replay()).isTrue();
        assertThat(second.data()).isEqualTo("created-1");
        assertThat(calls.get()).isEqualTo(1);
    }

    @Test
    void sensitiveFieldsAreExcludedFromFingerprint() {
        AtomicInteger calls = new AtomicInteger();
        Map<String, Object> firstPayload = Map.of(
                "targetUserId", "1001", "password", "secret-a", "captchaCode", "AB12");
        Map<String, Object> secondPayload = Map.of(
                "targetUserId", "1001", "password", "secret-b", "captchaCode", "ZZ99");

        IdempotencyResult<String> first = service.execute(
                "TEST_WRITE", "IDEM-KEY-0002", 100L, firstPayload, String.class,
                () -> "result-" + calls.incrementAndGet());
        IdempotencyResult<String> second = service.execute(
                "TEST_WRITE", "IDEM-KEY-0002", 100L, secondPayload, String.class,
                () -> "result-" + calls.incrementAndGet());

        assertThat(first.replay()).isFalse();
        assertThat(second.replay()).isTrue();
        assertThat(calls.get()).isEqualTo(1);
    }

    @Test
    void differentPayloadOrDifferentUserWithSameKeyReturns409With100006() {
        Map<String, Object> payload = Map.of("targetUserId", "1001");
        service.execute("TEST_WRITE", "IDEM-KEY-0003", 100L, payload, String.class, () -> "first");

        assertThatThrownBy(() -> service.execute(
                "TEST_WRITE", "IDEM-KEY-0003", 100L, Map.of("targetUserId", "1002"), String.class, () -> "second"))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getErrorCode().getCode()).isEqualTo(100006);
                    assertThat(exception.getErrorCode().getHttpStatus()).isEqualTo(409);
                });
        assertThatThrownBy(() -> service.execute(
                "TEST_WRITE", "IDEM-KEY-0003", 101L, payload, String.class, () -> "second"))
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.getErrorCode().getCode()).isEqualTo(100006));
    }

    @Test
    void expiredRecordIsReplacedAfter24HoursAndCleanupDeletesExpiredRecords() {
        Map<String, Object> payload = Map.of("targetUserId", "1001");
        service.execute("TEST_WRITE", "IDEM-KEY-0004", 100L, payload, String.class, () -> "first");
        clock.advance(Duration.ofHours(24).plusMinutes(1));

        IdempotencyResult<String> recreated = service.execute(
                "TEST_WRITE", "IDEM-KEY-0004", 100L, payload, String.class, () -> "recreated");
        assertThat(recreated.replay()).isFalse();
        assertThat(recreated.data()).isEqualTo("recreated");

        service.execute("TEST_WRITE", "IDEM-KEY-0005", 100L, payload, String.class, () -> "another");
        clock.advance(Duration.ofHours(25));
        service.cleanupExpiredRecords();
        assertThat(repository.size()).isZero();
    }

    @Test
    void invalidIdempotencyKeyReturns100001() {
        assertThatThrownBy(() -> service.execute(
                "TEST_WRITE", "short", 100L, Map.of(), String.class, () -> "x"))
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.getErrorCode().getCode()).isEqualTo(100001));
        assertThatThrownBy(() -> service.execute(
                "TEST_WRITE", "k".repeat(65), 100L, Map.of(), String.class, () -> "x"))
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.getErrorCode().getCode()).isEqualTo(100001));
        assertThatThrownBy(() -> service.execute(
                "TEST_WRITE", null, 100L, Map.of(), String.class, () -> "x"))
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.getErrorCode().getCode()).isEqualTo(100001));
    }

    @Test
    void concurrentSameKeyExecutesActionOnlyOnce() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        CountDownLatch startGate = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            java.util.concurrent.Callable<IdempotencyResult<String>> task = () -> {
                startGate.await();
                return service.execute(
                        "TEST_WRITE", "IDEM-KEY-0006", 100L, Map.of("targetUserId", "1001"), String.class,
                        () -> "result-" + calls.incrementAndGet());
            };
            Future<IdempotencyResult<String>> first = executor.submit(task);
            Future<IdempotencyResult<String>> second = executor.submit(task);
            startGate.countDown();
            IdempotencyResult<String> firstResult = first.get(5, TimeUnit.SECONDS);
            IdempotencyResult<String> secondResult = second.get(5, TimeUnit.SECONDS);

            assertThat(calls.get()).isEqualTo(1);
            assertThat(firstResult.data()).isEqualTo("result-1");
            assertThat(secondResult.data()).isEqualTo("result-1");
            assertThat(firstResult.replay() ^ secondResult.replay()).isTrue();
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void duplicateKeyRaisedByUniqueIndexMapsTo409Conflict100005() {
        repository.failNextInsertWithDuplicate = true;

        assertThatThrownBy(() -> service.execute(
                "TEST_WRITE", "IDEM-KEY-0007", 100L, Map.of("targetUserId", "1001"), String.class, () -> "x"))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getErrorCode().getCode()).isEqualTo(100005);
                    assertThat(exception.getErrorCode().getHttpStatus()).isEqualTo(409);
                });
    }

    private static final class InMemoryIdempotencyRepository implements IdempotencyRecordRepository {
        private final Map<String, IdempotencyRecord> records = new ConcurrentHashMap<>();
        private boolean failNextInsertWithDuplicate;

        String keyOf(String interfaceCode, String idempotencyKey) {
            return interfaceCode + "\n" + idempotencyKey;
        }

        int size() {
            return records.size();
        }

        @Override
        public synchronized Optional<IdempotencyRecord> find(String interfaceCode, String idempotencyKey) {
            return Optional.ofNullable(records.get(keyOf(interfaceCode, idempotencyKey)));
        }

        @Override
        public synchronized void insert(IdempotencyRecord record) {
            String key = keyOf(record.interfaceCode(), record.idempotencyKey());
            if (failNextInsertWithDuplicate || records.containsKey(key)) {
                failNextInsertWithDuplicate = false;
                throw new org.springframework.dao.DuplicateKeyException("duplicate idempotency key");
            }
            records.put(key, record);
        }

        @Override
        public synchronized int deleteExpiredByKey(String interfaceCode, String idempotencyKey, LocalDateTime now) {
            String key = keyOf(interfaceCode, idempotencyKey);
            IdempotencyRecord record = records.get(key);
            if (record != null && !record.expireTime().isAfter(now)) {
                records.remove(key);
                return 1;
            }
            return 0;
        }

        @Override
        public synchronized int deleteExpiredBefore(LocalDateTime now) {
            int before = records.size();
            records.entrySet().removeIf(entry -> !entry.getValue().expireTime().isAfter(now));
            return before - records.size();
        }
    }

    private static final class NoOpTransactionManager extends AbstractPlatformTransactionManager {
        @Override
        protected Object doGetTransaction() throws TransactionException {
            return new Object();
        }

        @Override
        protected void doBegin(Object transaction, TransactionDefinition definition) throws TransactionException {
            // 单元测试不开启真实事务。
        }

        @Override
        protected void doCommit(DefaultTransactionStatus status) throws TransactionException {
            // 单元测试无需提交事务。
        }

        @Override
        protected void doRollback(DefaultTransactionStatus status) throws TransactionException {
            // 单元测试无需回滚事务。
        }
    }
}
