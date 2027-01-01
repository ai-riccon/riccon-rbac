package com.riccon.rbac.auth.domain;

import java.time.LocalDateTime;

/**
 * 会话持久事实源领域对象。
 */
public record AuthSession(
        long id,
        long userId,
        String tokenDigest,
        LocalDateTime loginTime,
        LocalDateTime lastActiveTime,
        String sourceIp,
        LocalDateTime absoluteExpireTime,
        int sessionStatus,
        LocalDateTime invalidTime,
        int redisCleanupPending,
        int version) {

    /** 会话有效状态 ACTIVE。 */
    public static final int STATUS_ACTIVE = 1;
}
