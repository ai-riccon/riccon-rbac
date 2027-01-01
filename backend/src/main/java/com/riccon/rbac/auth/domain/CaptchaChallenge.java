package com.riccon.rbac.auth.domain;

/**
 * 图形验证码摘要记录，保存盐值与摘要，不保存验证码明文。
 */
public record CaptchaChallenge(String salt, String digest, long issuedAtMillis) {
}
