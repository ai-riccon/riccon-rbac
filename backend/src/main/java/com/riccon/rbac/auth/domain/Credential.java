package com.riccon.rbac.auth.domain;

import java.time.LocalDateTime;

/**
 * 用户凭证与登录失败锁定状态领域对象。
 */
public record Credential(
        long id,
        long userId,
        String passwordHash,
        LocalDateTime passwordChangedTime,
        int failedAttemptCount,
        LocalDateTime lockUntilTime,
        boolean passwordChangeRequired,
        int version) {
}
