package com.riccon.rbac.auth.interfaces;

/**
 * 图形验证码响应载荷（API-RBAC-001-01）。
 */
public record CaptchaResponse(String captchaId, String imageBase64, int expireSeconds) {
}
