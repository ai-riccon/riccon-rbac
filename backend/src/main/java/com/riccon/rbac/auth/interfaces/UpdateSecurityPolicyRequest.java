package com.riccon.rbac.auth.interfaces;

import jakarta.validation.constraints.NotNull;

/**
 * 安全策略保存请求（API-RBAC-001-07 UpdateSecurityPolicyRequest）：全量 9 项整数参数与 version，
 * 必填与类型由 Jakarta Validation 校验，范围与交叉合法性由领域规则校验并返回 110013。
 */
public record UpdateSecurityPolicyRequest(
        @NotNull(message = "密码最小长度不能为空") Integer passwordMinLength,
        @NotNull(message = "密码最大长度不能为空") Integer passwordMaxLength,
        @NotNull(message = "必需字符类别数不能为空") Integer passwordRequiredCategories,
        @NotNull(message = "密码有效期不能为空") Integer passwordExpireDays,
        @NotNull(message = "会话空闲有效期不能为空") Integer sessionIdleMinutes,
        @NotNull(message = "会话绝对有效期不能为空") Integer sessionAbsoluteHours,
        @NotNull(message = "图形验证码有效期不能为空") Integer captchaExpireMinutes,
        @NotNull(message = "连续登录失败阈值不能为空") Integer loginFailThreshold,
        @NotNull(message = "登录锁定时长不能为空") Integer loginLockMinutes,
        @NotNull(message = "版本号不能为空") Integer version) {
}
