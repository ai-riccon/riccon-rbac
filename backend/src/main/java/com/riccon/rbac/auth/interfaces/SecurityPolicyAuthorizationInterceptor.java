package com.riccon.rbac.auth.interfaces;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import com.riccon.rbac.audit.api.AuditConstants;
import com.riccon.rbac.auth.application.SecurityPolicyAuditLogger;
import com.riccon.rbac.platform.application.ClientIpResolver;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.platform.domain.TraceContext;
import com.riccon.rbac.platform.interfaces.JsonResponseWriter;
import com.riccon.rbac.role.api.PermissionCheckService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 安全策略接口权限拦截器：按请求方法实时校验 sys:security-policy:view/update 权限，
 * 无权限时先以独立事务记录失败操作审计（不记录变更前后值），再按统一信封返回 403/100003。
 * 平台 AuthorizationInterceptor 位于其他任务写域且不写权限失败审计，故在 auth 写域内以最高优先级完成该职责，
 * 控制器仍保留具体权限注解做纵深防御。
 */
@Component
public class SecurityPolicyAuthorizationInterceptor implements HandlerInterceptor {

    private static final Logger LOGGER = LoggerFactory.getLogger(SecurityPolicyAuthorizationInterceptor.class);

    static final String PERMISSION_VIEW = "sys:security-policy:view";
    static final String PERMISSION_UPDATE = "sys:security-policy:update";

    private final PermissionCheckService permissionCheckService;
    private final SecurityPolicyAuditLogger auditLogger;
    private final ClientIpResolver clientIpResolver;
    private final JsonResponseWriter responseWriter;

    public SecurityPolicyAuthorizationInterceptor(
            PermissionCheckService permissionCheckService,
            SecurityPolicyAuditLogger auditLogger,
            ClientIpResolver clientIpResolver,
            JsonResponseWriter responseWriter) {
        this.permissionCheckService = permissionCheckService;
        this.auditLogger = auditLogger;
        this.clientIpResolver = clientIpResolver;
        this.responseWriter = responseWriter;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if (!(handler instanceof HandlerMethod)) {
            return true;
        }
        String requiredPermission = requiredPermission(request.getMethod());
        if (requiredPermission == null) {
            return true;
        }
        AuthContext context = (AuthContext) request.getAttribute(AuthContext.REQUEST_ATTRIBUTE);
        if (context == null) {
            // 缺少认证上下文由认证过滤器与平台授权拦截器按 401/100002 默认拒绝。
            return true;
        }
        if (hasRequiredPermission(context, requiredPermission, request)) {
            return true;
        }
        auditLogger.recordFailure(
                context,
                clientIpResolver.resolve(request),
                AuditConstants.OPERATION_UPDATE_SECURITY_POLICY,
                ApiErrorCode.COMMON_FORBIDDEN.getMessage());
        responseWriter.writeError(
                request,
                response,
                ApiErrorCode.COMMON_FORBIDDEN,
                ApiErrorCode.COMMON_FORBIDDEN.getMessage());
        return false;
    }

    private String requiredPermission(String method) {
        if ("GET".equalsIgnoreCase(method)) {
            return PERMISSION_VIEW;
        }
        if ("PUT".equalsIgnoreCase(method)) {
            return PERMISSION_UPDATE;
        }
        return null;
    }

    private boolean hasRequiredPermission(AuthContext context, String requiredPermission, HttpServletRequest request) {
        try {
            return permissionCheckService.hasPermission(context.userId(), requiredPermission);
        } catch (RuntimeException exception) {
            LOGGER.error(
                    "安全策略权限求值异常，按默认拒绝处理 traceId={} permission={}",
                    TraceContext.current(request),
                    requiredPermission,
                    exception);
            return false;
        }
    }
}
