package com.riccon.rbac.user.api;

/**
 * 登录与凭证校验所需的用户最小信息，仅暴露认证链路必要字段。
 *
 * @param userId 用户标识
 * @param loginAccount 登录账号
 * @param realName 姓名
 * @param deptId 归属部门标识
 * @param enableStatus 账号状态：1 启用，2 停用
 */
public record UserLoginInfo(
        long userId, String loginAccount, String realName, long deptId, int enableStatus) {

    public static final int STATUS_ENABLED = 1;

    public boolean isEnabled() {
        return enableStatus == STATUS_ENABLED;
    }
}
