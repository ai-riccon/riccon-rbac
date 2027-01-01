package com.riccon.rbac.role.application;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.riccon.rbac.role.application.permission.PermissionDeniedMetrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

/**
 * 权限拒绝计数指标单元测试：拒绝事件递增 Micrometer Counter 且名称固定。
 */
class PermissionDeniedMetricsTest {

    @Tag("AC-ROLE-02-06")
    @Test
    void recordDeniedIncrementsNamedCounter() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        PermissionDeniedMetrics metrics = new PermissionDeniedMetrics(registry);

        Counter counter = registry.find(PermissionDeniedMetrics.METRIC_NAME).counter();
        assertThat(PermissionDeniedMetrics.METRIC_NAME)
                .isEqualTo("riccon_rbac_permission_denied_total");
        assertThat(counter).isNotNull();
        assertThat(counter.count()).isZero();

        metrics.recordDenied();
        assertThat(counter.count()).isEqualTo(1.0d);

        metrics.recordDenied();
        assertThat(counter.count()).isEqualTo(2.0d);
    }
}
