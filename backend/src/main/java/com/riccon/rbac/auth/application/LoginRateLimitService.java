package com.riccon.rbac.auth.application;

import java.time.Clock;

import org.springframework.stereotype.Service;

import com.riccon.rbac.auth.domain.LoginRateLimiter;
import com.riccon.rbac.platform.config.PlatformProperties;

/**
 * 登录请求频率限制服务：账号与来源地址双维度 1 分钟滑动窗口。
 */
@Service
public class LoginRateLimitService {

    private static final String ACCOUNT_KEY_PREFIX = "rbac:auth:login-rate:account:";
    private static final String IP_KEY_PREFIX = "rbac:auth:login-rate:ip:";

    private final LoginRateLimiter loginRateLimiter;
    private final PlatformProperties properties;
    private final Clock clock;

    public LoginRateLimitService(
            LoginRateLimiter loginRateLimiter, PlatformProperties properties, Clock clock) {
        this.loginRateLimiter = loginRateLimiter;
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * 尝试记录一次登录请求，超出账号阈值 10 次或来源地址阈值 20 次返回 false。
     */
    public boolean tryAcquire(String loginAccount, String sourceIp) {
        String accountKey = ACCOUNT_KEY_PREFIX + loginAccount;
        String ipKey = IP_KEY_PREFIX + sourceIp;
        return loginRateLimiter.tryAcquire(
                accountKey,
                ipKey,
                properties.getLoginAccountRateLimitPerMinute(),
                properties.getLoginIpRateLimitPerMinute(),
                properties.getLoginRateWindowSeconds(),
                clock.millis());
    }
}
