package com.riccon.rbac.audit.application.export;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

import org.springframework.stereotype.Component;

/**
 * 审计导出并发限流器：单用户同一时刻最多 1 个导出（合并操作审计与登录日志），
 * 单实例全局最多 10 个导出；租约关闭幂等释放。
 */
@Component
public class AuditExportConcurrencyLimiter {

    private static final int MAX_PER_USER = 1;
    private static final int MAX_GLOBAL = 10;

    // 单例共享可变计数，全部读写都在 synchronized 临界区内完成，保证获取与释放原子性。
    private final Map<Long, Integer> activeByUser = new HashMap<>();
    private int activeTotal;

    /** 尝试获取导出租约；达到单用户或全局上限时返回空。 */
    public synchronized Optional<Lease> tryAcquire(long userId) {
        int userActive = activeByUser.getOrDefault(userId, 0);
        if (activeTotal >= MAX_GLOBAL || userActive >= MAX_PER_USER) {
            return Optional.empty();
        }
        activeByUser.put(userId, userActive + 1);
        activeTotal++;
        return Optional.of(new Lease(this, userId));
    }

    private synchronized void release(long userId) {
        Integer current = activeByUser.get(userId);
        if (current == null) {
            return;
        }
        if (current <= 1) {
            activeByUser.remove(userId);
        } else {
            activeByUser.put(userId, current - 1);
        }
        if (activeTotal > 0) {
            activeTotal--;
        }
    }

    /** 导出租约：关闭时释放一次用户与全局计数。 */
    public static final class Lease implements AutoCloseable {

        private final AuditExportConcurrencyLimiter limiter;
        private final long userId;
        private final AtomicBoolean closed = new AtomicBoolean(false);

        private Lease(AuditExportConcurrencyLimiter limiter, long userId) {
            this.limiter = limiter;
            this.userId = userId;
        }

        /** 幂等释放租约，重复关闭不重复扣减计数。 */
        @Override
        public void close() {
            if (closed.compareAndSet(false, true)) {
                limiter.release(userId);
            }
        }
    }
}
