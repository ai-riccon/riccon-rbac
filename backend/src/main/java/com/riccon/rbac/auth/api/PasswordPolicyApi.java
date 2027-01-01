package com.riccon.rbac.auth.api;

/**
 * MOD-AUTH 对外公开的密码复杂度校验与 BCrypt 散列/匹配能力接口（IF-AUTH-10）。
 */
public interface PasswordPolicyApi {

    /**
     * 按当前安全策略校验密码长度与字符类别，不满足时抛出 110008/110009/110010 业务异常。
     *
     * @param rawPassword 明文密码，仅当次校验使用，不写入日志
     */
    void validatePassword(String rawPassword);

    /**
     * 对满足策略的明文密码执行 BCrypt 不可逆散列。
     *
     * @param rawPassword 明文密码
     * @return BCrypt 散列值
     */
    String hashPassword(String rawPassword);

    /**
     * 以 BCrypt 恒定时间语义校验明文密码与存储散列是否匹配。
     *
     * @param rawPassword 明文密码
     * @param passwordHash 存储的 BCrypt 散列
     * @return 匹配时返回 true
     */
    boolean matchesPassword(String rawPassword, String passwordHash);
}
