package com.riccon.rbac.audit.application.export;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * 审计导出并发限流器单元测试：验证单用户上限 1、单实例全局上限 10 与租约幂等释放。
 */
class AuditExportConcurrencyLimiterTest {

    @Test
    @Tag("AC-AUDIT-01-12")
    void singleUserIsLimitedToOneConcurrentExportAcrossTypes() {
        AuditExportConcurrencyLimiter limiter = new AuditExportConcurrencyLimiter();

        Optional<AuditExportConcurrencyLimiter.Lease> first = limiter.tryAcquire(100L);

        assertThat(first).isPresent();
        assertThat(limiter.tryAcquire(100L)).isEmpty();
        first.orElseThrow().close();
        Optional<AuditExportConcurrencyLimiter.Lease> again = limiter.tryAcquire(100L);
        assertThat(again).isPresent();
        again.orElseThrow().close();
    }

    @Test
    @Tag("AC-AUDIT-01-12")
    void globalLimitIsTenConcurrentExportsAndReleaseRestoresCapacity() {
        AuditExportConcurrencyLimiter limiter = new AuditExportConcurrencyLimiter();
        List<AuditExportConcurrencyLimiter.Lease> leases = new ArrayList<>();
        for (long userId = 1; userId <= 10; userId++) {
            Optional<AuditExportConcurrencyLimiter.Lease> lease = limiter.tryAcquire(userId);
            assertThat(lease).as("user " + userId).isPresent();
            leases.add(lease.orElseThrow());
        }

        assertThat(limiter.tryAcquire(11L)).isEmpty();

        AuditExportConcurrencyLimiter.Lease released = leases.remove(0);
        released.close();
        released.close();
        assertThat(limiter.tryAcquire(11L)).isPresent();
        leases.forEach(AuditExportConcurrencyLimiter.Lease::close);
    }
}
