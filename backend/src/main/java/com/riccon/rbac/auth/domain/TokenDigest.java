package com.riccon.rbac.auth.domain;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * 会话令牌与验证码摘要工具，仅使用 SHA-256 不可逆摘要。
 */
public final class TokenDigest {

    private TokenDigest() {
    }

    /**
     * 计算 UTF-8 文本的 SHA-256 十六进制摘要（64 位小写十六进制）。
     */
    public static String sha256Hex(String value) {
        try {
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
            byte[] digest = messageDigest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("SHA-256 摘要计算失败", exception);
        }
    }
}
