package com.riccon.rbac.platform.domain;

import java.time.LocalDateTime;

/**
 * 幂等记录领域对象，对应 platform_idempotency_record 表的业务字段。
 */
public record IdempotencyRecord(
        String interfaceCode,
        String idempotencyKey,
        String requestHash,
        int responseStatus,
        String responseSnapshot,
        LocalDateTime expireTime) {
}
