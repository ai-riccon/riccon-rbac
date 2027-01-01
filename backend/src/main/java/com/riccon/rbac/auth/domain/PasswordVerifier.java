package com.riccon.rbac.auth.domain;

/**
 * 密码散列匹配网关接口，由基础设施层调用 BCrypt 实现。
 */
public interface PasswordVerifier {

    /**
     * 校验明文密码与存储的密码散列是否匹配。
     */
    boolean matches(String rawPassword, String passwordHash);
}
