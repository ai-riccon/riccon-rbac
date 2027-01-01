package com.riccon.rbac.auth.domain;

import java.time.LocalDateTime;

/**
 * 凭证管理领域仓储接口：仅访问 auth_credential，供用户初始化/重置/删除协作使用。
 */
public interface CredentialAdminRepository {

    /**
     * 新增用户凭证记录。
     *
     * @param userId 用户标识
     * @param passwordHash BCrypt 散列
     * @param changedTime 密码设置时间
     * @param passwordChangeRequired 是否强制改密
     */
    void insert(long userId, String passwordHash, LocalDateTime changedTime, boolean passwordChangeRequired);

    /**
     * 按用户重置凭证并清零失败计数与锁定、递增 version。
     *
     * @return 更新行数
     */
    int resetPassword(long userId, String passwordHash, LocalDateTime changedTime, boolean passwordChangeRequired);

    /**
     * 物理删除用户凭证。
     *
     * @param userId 用户标识
     * @return 删除行数
     */
    int deleteByUserId(long userId);
}
