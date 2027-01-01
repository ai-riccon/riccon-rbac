package com.riccon.rbac.auth.interfaces;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.riccon.rbac.auth.api.SessionValidator;
import com.riccon.rbac.platform.interfaces.JsonResponseWriter;

/**
 * 修改本人密码专用无状态安全过滤链：仅匹配 /v1/auth/password/change 并挂载
 * PasswordChangeAuthenticationFilter，允许密码过期与强制改密会话调用改密接口，
 * 其余路径继续由平台过滤链处理（平台写域外适配，不改 platform 文件）。
 */
@Configuration
public class PasswordChangeSecurityConfig {

    /**
     * 注册最高优先级安全过滤链，仅匹配修改本人密码路径。
     */
    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    public SecurityFilterChain passwordChangeSecurityFilterChain(
            HttpSecurity http,
            SessionValidator sessionValidator,
            JsonResponseWriter responseWriter) throws Exception {
        PasswordChangeAuthenticationFilter authenticationFilter =
                new PasswordChangeAuthenticationFilter(sessionValidator, responseWriter);
        http.securityMatcher("/v1/auth/password/change")
                .csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll())
                .addFilterBefore(authenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
