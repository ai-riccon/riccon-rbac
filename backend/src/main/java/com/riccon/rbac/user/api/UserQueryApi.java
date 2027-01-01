package com.riccon.rbac.user.api;

import java.util.Optional;

/**
 * MOD-USER 面向认证与授权链路公开的只读应用接口（IF-USER-12）。
 */
public interface UserQueryApi {

    /**
     * 按登录账号查询未删除用户的最小登录信息。
     *
     * @param loginAccount 登录账号
     * @return 存在时返回用户信息，否则为空
     */
    Optional<UserLoginInfo> findByLoginAccount(String loginAccount);

    /**
     * 按用户标识查询用户存在性、启用状态与角色集合。
     *
     * @param userId 用户标识
     * @return 存在时返回访问信息，否则为空
     */
    Optional<UserAccessInfo> findAccessByUserId(long userId);
}
