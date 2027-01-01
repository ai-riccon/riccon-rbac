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
    /** 到期失效状态 EXPIRED。 */
    public static final int STATUS_EXPIRED = 2;
    /** 主动退出状态 LOGOUT。 */
    public static final int STATUS_LOGOUT = 3;
    /** 强制下线状态 FORCED_OFFLINE。 */
    public static final int STATUS_FORCED_OFFLINE = 4;
    /** 其他失效状态 INVALIDATED。 */
    public static final int STATUS_INVALIDATED = 5;
}
