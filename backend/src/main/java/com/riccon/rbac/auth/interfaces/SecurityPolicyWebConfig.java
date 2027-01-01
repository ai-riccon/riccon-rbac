package com.riccon.rbac.auth.interfaces;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 安全策略接口 Web MVC 配置：以最高优先级挂载权限与失败审计拦截器，先于平台授权拦截器执行。
 */
@Configuration
public class SecurityPolicyWebConfig implements WebMvcConfigurer {

    private final SecurityPolicyAuthorizationInterceptor securityPolicyAuthorizationInterceptor;

    public SecurityPolicyWebConfig(SecurityPolicyAuthorizationInterceptor securityPolicyAuthorizationInterceptor) {
        this.securityPolicyAuthorizationInterceptor = securityPolicyAuthorizationInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(securityPolicyAuthorizationInterceptor)
                .addPathPatterns("/v1/auth/security-policy")
                .order(Ordered.HIGHEST_PRECEDENCE);
    }
}
