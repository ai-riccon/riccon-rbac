package com.riccon.rbac.auth.interfaces;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 修改本人密码请求体（API-RBAC-001-08），三个密码字段均必填且不写入日志与幂等快照。
 */
public record ChangePasswordRequest(
        @NotNull(message = "原密码不能为空") @Size(min = 1, max = 128, message = "原密码长度不能超过 128") String oldPassword,
        @NotNull(message = "新密码不能为空") @Size(min = 1, max = 128, message = "新密码长度不能超过 128") String newPassword,
        @NotNull(message = "确认新密码不能为空") @Size(min = 1, max = 128, message = "确认新密码长度不能超过 128")
        String confirmPassword) {
}
