package com.riccon.rbac.user.domain;

import java.time.LocalDateTime;

/**
 * 用户账号领域对象（user_account 未删除行）。
 */
public record UserAccount(
        long id,
        String loginAccount,
        String realName,
        long deptId,
        UserEnableStatus enableStatus,
        boolean initialAdmin,
        int version,
        LocalDateTime createTime,
        LocalDateTime updateTime) {
}
