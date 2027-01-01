package com.riccon.rbac.role.application.permission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

/**
 * IF-ROLE-12 实时权限校验实现单元测试：正常允许/拒绝、空白权限默认拒绝与权限求值异常失败关闭及拒绝指标。
 */
class PermissionCheckServiceImplTest {

    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private final PermissionDeniedMetrics metrics = new PermissionDeniedMetrics(registry);
    private final PermissionEvaluationService evaluationService = mock(PermissionEvaluationService.class);
    private final PermissionCheckServiceImpl service =
            new PermissionCheckServiceImpl(evaluationService, metrics);

    @Tag("AC-ROLE-02-05")
    @Test
    void exceptionDuringEvaluationDeniesAndIncrementsDeniedMetric() {
        when(evaluationService.evaluate(42L)).thenThrow(new IllegalStateException("dependency unavailable"));

        boolean allowed = service.hasPermission(42L, "sys:user:list");

        assertThat(allowed).isFalse();
        assertThat(deniedCount()).isEqualTo(1.0d);
    }

    @Tag("AC-ROLE-02-01")
    @Test
    void allowedPermissionDoesNotIncrementDeniedMetricWhileDeniedAndBlankDo() {
        when(evaluationService.evaluate(7L)).thenReturn(new PermissionSnapshot(
                true, false, List.of("sys:user:list"), List.of()));

        assertThat(service.hasPermission(7L, "sys:user:list")).isTrue();
        assertThat(deniedCount()).isZero();

        assertThat(service.hasPermission(7L, "sys:user:delete")).isFalse();
        assertThat(deniedCount()).isEqualTo(1.0d);

        assertThat(service.hasPermission(7L, " ")).isFalse();
        assertThat(service.hasPermission(7L, null)).isFalse();
        assertThat(deniedCount()).isEqualTo(3.0d);
    }

    private double deniedCount() {
        Counter counter = registry.find(PermissionDeniedMetrics.METRIC_NAME).counter();
        return counter == null ? 0.0d : counter.count();
    }
}
