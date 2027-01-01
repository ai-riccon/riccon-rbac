package com.riccon.rbac.auth.infra;

import java.security.SecureRandom;

import org.springframework.stereotype.Component;

import com.riccon.rbac.auth.domain.CaptchaCodeGenerator;

/**
 * 基于 SecureRandom 的图形验证码文本生成器，去除易混淆字符。
 */
@Component
public class SecureRandomCaptchaCodeGenerator implements CaptchaCodeGenerator {

    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 4;

    private final SecureRandom secureRandom = new SecureRandom();

    @Override
    public String generate() {
        StringBuilder builder = new StringBuilder(CODE_LENGTH);
        for (int index = 0; index < CODE_LENGTH; index++) {
            builder.append(ALPHABET.charAt(secureRandom.nextInt(ALPHABET.length())));
        }
        return builder.toString();
    }
}
