package com.riccon.rbac.auth.domain;

/**
 * 高熵随机不透明会话令牌生成器。
 */
public interface TokenGenerator {

    /**
     * 生成一次性的高熵不透明令牌原文。
     */
    String generate();
}
