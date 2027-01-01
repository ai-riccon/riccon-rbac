package com.riccon.rbac.auth.application;

/**
 * 验证码生成结果视图。
 *
 * @param captchaId 一次性验证码标识
 * @param imageBase64 PNG 图片 Base64（不带 data URI 前缀）
 * @param expireSeconds 有效秒数
 */
public record CaptchaView(String captchaId, String imageBase64, int expireSeconds) {
}
