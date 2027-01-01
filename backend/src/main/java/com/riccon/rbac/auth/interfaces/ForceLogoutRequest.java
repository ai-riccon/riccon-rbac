package com.riccon.rbac.auth.interfaces;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 按用户强制下线请求体（API-RBAC-001-05 ForceLogoutRequest）。
 */
public record ForceLogoutRequest(
        @NotBlank(message = "用户标识不能为空") @Size(max = 64, message = "用户标识长度不能超过 64") String userId) {
}
