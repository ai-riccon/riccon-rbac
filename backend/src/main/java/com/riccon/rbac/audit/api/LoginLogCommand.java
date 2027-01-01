package com.riccon.rbac.audit.api;

import java.time.LocalDateTime;

/**
 * 登录日志写入命令，禁止携带密码、验证码、令牌或密码散列。
 */
public record LoginLogCommand(
        LocalDateTime operateTime,
        String loginAccount,
        int eventType,
        String sourceIp,
        int resultStatus,
        String failureReason,
        long operatorId,
        String operatorAccount) {
}
