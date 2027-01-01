package com.riccon.rbac.auth.api;

/**
 * IF-AUTH-12/IF-AUTH-13 凭证管理公开应用接口：策略校验、BCrypt 散列、强制改密、版本递增与不可逆清除。
 */
public interface CredentialAdminApi {

    /**
     * 为新用户创建凭证：校验密码策略、写入 BCrypt 散列、置强制改密、初始失败次数与锁定为空。
     *
     * @param userId 用户标识
     * @param rawPassword 明文初始密码
     */
    void createCredential(long userId, String rawPassword);

    /**
     * 重置用户凭证：校验密码策略、写入 BCrypt 散列、置强制改密、清零失败计数与锁定并递增 version。
     *
     * @param userId 用户标识
     * @param rawPassword 明文新密码
     */
    void resetCredential(long userId, String rawPassword);

    /**
     * 不可逆物理清除用户凭证记录（删除事务内调用）。
     *
     * @param userId 用户标识
     */
    void purgeCredential(long userId);
}
