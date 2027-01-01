package com.riccon.rbac.auth.api;

import java.util.Optional;

import com.riccon.rbac.platform.domain.AuthContext;

/**
 * MOD-AUTH 面向平台认证过滤器公开的会话校验接口（IF-AUTH-09 最小通道）。
 */
public interface SessionValidator {

    /**
     * 校验不透明会话令牌并解析认证上下文。
     *
     * @param rawToken Authorization Bearer 令牌原文
     * @return 会话有效且用户启用时返回认证上下文，否则为空
     * @throws com.riccon.rbac.platform.domain.BusinessException Redis 依赖不可用时抛出 100007 失败关闭
     */
    Optional<AuthContext> validate(String rawToken);
}
