package com.riccon.rbac.platform;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Objects;

/**
 * 可在集成测试中推进与重置的可控时钟，用于验证过期、锁定与滑动窗口边界。
 */
public final class MutableClock extends Clock {

    private final ZoneId zoneId;
    private Instant currentInstant;

    public MutableClock(Instant initialInstant, ZoneId zoneId) {
        this.currentInstant = Objects.requireNonNull(initialInstant, "initialInstant");
        this.zoneId = Objects.requireNonNull(zoneId, "zoneId");
    }

    public void setInstant(Instant instant) {
        this.currentInstant = Objects.requireNonNull(instant, "instant");
    }

    public void advance(Duration duration) {
        this.currentInstant = this.currentInstant.plus(Objects.requireNonNull(duration, "duration"));
    }

    @Override
    public ZoneId getZone() {
        return zoneId;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return new MutableClock(currentInstant, zone);
    }

    @Override
    public Instant instant() {
        return currentInstant;
    }
}
