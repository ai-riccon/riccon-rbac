package com.riccon.rbac.platform.domain;

/**
 * 认证上下文，仅来自服务端会话校验结果，禁止由请求参数构造。
 *
 * @param userId 用户标识
 * @param loginAccount 登录账号
 * @param realName 姓名
 * @param deptId 归属部门标识
 * @param tokenDigest 会话令牌摘要
 * @param passwordChangeRequired 是否须先修改密码
 * @param passwordExpired 密码是否已过期
 */
public record AuthContext(
        long userId,
        String loginAccount,
        String realName,
        long deptId,
        String tokenDigest,
        boolean passwordChangeRequired,
        boolean passwordExpired) {

    /** 请求属性名，供认证过滤器写入、控制器与授权拦截器读取。 */
    public static final String REQUEST_ATTRIBUTE = "riccon.auth.context";

    public AuthContext(long userId, String loginAccount, String realName, long deptId, String tokenDigest) {
        this(userId, loginAccount, realName, deptId, tokenDigest, false, false);
    }
}
