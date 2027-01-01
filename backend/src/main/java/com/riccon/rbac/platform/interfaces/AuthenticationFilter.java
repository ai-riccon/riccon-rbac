package com.riccon.rbac.platform.interfaces;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import com.riccon.rbac.auth.api.SessionValidator;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.platform.domain.BusinessException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 认证过滤器：解析 Bearer 令牌并解析会话上下文，未认证或依赖故障按失败关闭返回统一错误。
 */
public class AuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final Set<String> PUBLIC_PATHS = Set.of("/v1/auth/captcha", "/v1/auth/login");
    private static final Set<String> PASSWORD_FLAG_EXEMPT_PATHS =
            Set.of("/v1/auth/session", "/v1/auth/logout");

    private final SessionValidator sessionValidator;
    private final JsonResponseWriter responseWriter;

    public AuthenticationFilter(SessionValidator sessionValidator, JsonResponseWriter responseWriter) {
        this.sessionValidator = sessionValidator;
        this.responseWriter = responseWriter;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if (!requiresAuthentication(request)) {
            filterChain.doFilter(request, response);
            return;
        }
        String token = extractBearerToken(request);
        if (token == null) {
            responseWriter.writeError(
                    request, response, ApiErrorCode.COMMON_UNAUTHORIZED, ApiErrorCode.COMMON_UNAUTHORIZED.getMessage());
            return;
        }
        try {
            Optional<AuthContext> contextOptional = sessionValidator.validate(token);
            if (contextOptional.isEmpty()) {
                responseWriter.writeError(
                        request,
                        response,
                        ApiErrorCode.COMMON_UNAUTHORIZED,
                        ApiErrorCode.COMMON_UNAUTHORIZED.getMessage());
                return;
            }
            AuthContext context = contextOptional.get();
            if (!PASSWORD_FLAG_EXEMPT_PATHS.contains(request.getRequestURI())) {
                if (context.passwordExpired()) {
                    responseWriter.writeError(
                            request,
                            response,
                            ApiErrorCode.AUTH_PASSWORD_EXPIRED,
                            ApiErrorCode.AUTH_PASSWORD_EXPIRED.getMessage());
                    return;
                }
                if (context.passwordChangeRequired()) {
                    responseWriter.writeError(
                            request,
                            response,
                            ApiErrorCode.AUTH_PASSWORD_CHANGE_REQUIRED,
                            ApiErrorCode.AUTH_PASSWORD_CHANGE_REQUIRED.getMessage());
                    return;
                }
            }
            request.setAttribute(AuthContext.REQUEST_ATTRIBUTE, context);
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(context, null, List.of());
            SecurityContextHolder.getContext().setAuthentication(authentication);
            filterChain.doFilter(request, response);
        } catch (BusinessException exception) {
            responseWriter.writeError(request, response, exception.getErrorCode(), exception.getMessage());
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private boolean requiresAuthentication(HttpServletRequest request) {
        String path = request.getRequestURI();
        if (!path.startsWith("/v1/")) {
            return false;
        }
        return !PUBLIC_PATHS.contains(path);
    }

    private String extractBearerToken(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith(BEARER_PREFIX)) {
            return null;
        }
        String token = authorization.substring(BEARER_PREFIX.length()).trim();
        return token.isEmpty() ? null : token;
    }
}
