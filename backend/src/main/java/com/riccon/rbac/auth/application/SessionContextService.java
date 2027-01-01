package com.riccon.rbac.auth.application;

import org.springframework.stereotype.Service;

import com.riccon.rbac.auth.domain.AccountMasker;
import com.riccon.rbac.platform.domain.AuthContext;

/**
 * 会话上下文解析服务：按认证上下文返回脱敏身份与强制改密/密码过期标记。
 */
@Service
public class SessionContextService {

    /**
     * 构造当前会话认证上下文视图。
     */
    public SessionContextView getSessionContext(AuthContext context) {
        return new SessionContextView(
                String.valueOf(context.userId()),
                AccountMasker.maskLoginAccount(context.loginAccount()),
                AccountMasker.maskRealName(context.realName()),
                String.valueOf(context.deptId()),
                context.passwordChangeRequired(),
                context.passwordExpired());
    }
}
