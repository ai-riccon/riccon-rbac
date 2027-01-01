package com.riccon.rbac.auth.domain;

/**
 * 图形验证码图片渲染网关接口，由基础设施层使用 Java 2D 实现。
 */
public interface CaptchaImageGateway {

    /**
     * 将验证码文本渲染为 PNG 并返回不带 data URI 前缀的 Base64 字符串。
     */
    String render(String captchaCode);
}
