package com.riccon.rbac.role.application.permission;

import org.springframework.stereotype.Component;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

/**
 * 权限拒绝计数指标：权限求值拒绝或依赖异常默认拒绝时递增 Micrometer Counter。
 */
@Component
public class PermissionDeniedMetrics {

    /** 项目权限拒绝次数指标名（服务名_指标名_单位）。 */
    public static final String METRIC_NAME = "riccon_rbac_permission_denied_total";

    private final Counter deniedCounter;

    public PermissionDeniedMetrics(MeterRegistry meterRegistry) {
        this.deniedCounter = Counter.builder(METRIC_NAME)
                .description("权限实时校验拒绝或异常默认拒绝次数")
                .register(meterRegistry);
    }

    /**
     * 记录一次权限拒绝事件。
     */
    public void recordDenied() {
        deniedCounter.increment();
    }
}
