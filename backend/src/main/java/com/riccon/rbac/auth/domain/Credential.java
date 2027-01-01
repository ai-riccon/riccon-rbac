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

    /**
     * 判断密码自最近一次设置或修改起是否已满有效期（now 大于等于到期时刻即视为过期）。
     *
     * @param now 当前业务时间
     * @param passwordExpireDays 当前安全策略密码有效期天数
     * @return 密码已过期返回 true，未设置时间或未满有效期返回 false
     */
    public boolean isPasswordExpired(LocalDateTime now, int passwordExpireDays) {
        return passwordChangedTime != null
                && !passwordChangedTime.plusDays(passwordExpireDays).isAfter(now);
    }
}
