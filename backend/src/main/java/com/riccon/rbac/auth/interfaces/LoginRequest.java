package com.riccon.rbac.auth.interfaces;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 登录认证请求体（API-RBAC-001-02）。
 */
public record LoginRequest(
        @NotBlank(message = "登录账号不能为空") @Size(max = 64, message = "登录账号长度不能超过 64") String loginAccount,
        @NotBlank(message = "登录密码不能为空") @Size(max = 128, message = "登录密码长度不能超过 128") String password,
        @Size(max = 64, message = "验证码标识长度不能超过 64") String captchaId,
        @Size(max = 10, message = "验证码长度不能超过 10") String captchaCode) {
}
