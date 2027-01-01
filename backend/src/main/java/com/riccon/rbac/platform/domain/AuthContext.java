package com.riccon.rbac.platform.domain;

/**
 * 认证上下文，仅来自服务端会话校验结果，禁止由请求参数构造。
 *
 * @param userId 用户标识
 * @param loginAccount 登录账号
 * @param realName 姓名
 * @param deptId 归属部门标识
 * @param tokenDigest 会话令牌摘要
 */
public record AuthContext(long userId, String loginAccount, String realName, long deptId, String tokenDigest) {

    /** 请求属性名，供认证过滤器写入、控制器与授权拦截器读取。 */
    public static final String REQUEST_ATTRIBUTE = "riccon.auth.context";
}
