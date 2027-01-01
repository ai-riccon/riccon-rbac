package com.riccon.rbac.platform.interfaces;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.platform.domain.TraceContext;
import com.riccon.rbac.role.api.PermissionCheckService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 授权拦截器：对受保护接口实时校验权限标识，缺少声明、认证上下文或权限求值异常一律默认拒绝。
 */
@Component
public class AuthorizationInterceptor implements HandlerInterceptor {

    private static final Logger LOGGER = LoggerFactory.getLogger(AuthorizationInterceptor.class);

    private final PermissionCheckService permissionCheckService;
    private final JsonResponseWriter responseWriter;

    public AuthorizationInterceptor(
            PermissionCheckService permissionCheckService, JsonResponseWriter responseWriter) {
        this.permissionCheckService = permissionCheckService;
        this.responseWriter = responseWriter;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        RequiresPermission annotation = resolveAnnotation(handlerMethod);
        if (annotation == null) {
            return deny(request, response, ApiErrorCode.COMMON_FORBIDDEN, ApiErrorCode.COMMON_FORBIDDEN.getMessage());
        }
        if (RequiresPermission.PUBLIC.equals(annotation.value())) {
            return true;
        }
        AuthContext context = (AuthContext) request.getAttribute(AuthContext.REQUEST_ATTRIBUTE);
        if (context == null) {
            return deny(request, response, ApiErrorCode.COMMON_UNAUTHORIZED, ApiErrorCode.COMMON_UNAUTHORIZED.getMessage());
        }
        if (RequiresPermission.AUTHENTICATED.equals(annotation.value())) {
            return true;
        }
        try {
            if (permissionCheckService.hasPermission(context.userId(), annotation.value())) {
                return true;
            }
        } catch (RuntimeException exception) {
            LOGGER.error(
                    "权限求值异常，按默认拒绝处理 traceId={} permission={}",
                    TraceContext.current(request),
                    annotation.value(),
                    exception);
        }
        return deny(request, response, ApiErrorCode.COMMON_FORBIDDEN, ApiErrorCode.COMMON_FORBIDDEN.getMessage());
    }

    private RequiresPermission resolveAnnotation(HandlerMethod handlerMethod) {
        RequiresPermission methodAnnotation = handlerMethod.getMethodAnnotation(RequiresPermission.class);
        if (methodAnnotation != null) {
            return methodAnnotation;
        }
        return handlerMethod.getBeanType().getAnnotation(RequiresPermission.class);
    }

    private boolean deny(
            HttpServletRequest request, HttpServletResponse response, ApiErrorCode errorCode, String message)
            throws IOException {
        responseWriter.writeError(request, response, errorCode, message);
        return false;
    }
}
