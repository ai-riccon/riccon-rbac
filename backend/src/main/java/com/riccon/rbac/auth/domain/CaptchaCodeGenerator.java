package com.riccon.rbac.auth.domain;

/**
 * 图形验证码文本生成器，生产实现使用 SecureRandom，测试可注入确定性实现。
 */
public interface CaptchaCodeGenerator {

    /**
     * 生成验证码文本。
     */
    String generate();
}
