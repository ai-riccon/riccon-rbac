package com.riccon.rbac.auth.domain;

/**
 * 密码不可逆散列网关接口，由基础设施层调用 BCrypt 实现。
 */
public interface PasswordHasher {

    /**
     * 对明文密码执行自适应加盐散列，返回不可逆散列值。
     */
    String encode(String rawPassword);
}
