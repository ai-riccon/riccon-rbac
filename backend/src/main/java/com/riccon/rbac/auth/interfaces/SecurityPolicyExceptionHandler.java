package com.riccon.rbac.auth.interfaces;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import com.riccon.rbac.audit.api.AuditConstants;
import com.riccon.rbac.auth.application.SecurityPolicyAuditLogger;
import com.riccon.rbac.auth.application.SecurityPolicyOperationException;
import com.riccon.rbac.platform.application.ClientIpResolver;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.ApiResponse;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.platform.domain.TraceContext;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

/**
 * 安全策略接口局部异常处理：将 110013 非法参数转换为统一响应信封；
 * 参数缺失/类型错误返回 100001，并为修改请求以独立事务补写失败操作审计。
 */
@RestControllerAdvice(assignableTypes = SecurityPolicyController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class SecurityPolicyExceptionHandler {

    private static final String INVALID_PARAM_REASON = "请求参数不合法";

    private final SecurityPolicyAuditLogger auditLogger;
    private final ClientIpResolver clientIpResolver;

    public SecurityPolicyExceptionHandler(
            SecurityPolicyAuditLogger auditLogger, ClientIpResolver clientIpResolver) {
        this.auditLogger = auditLogger;
        this.clientIpResolver = clientIpResolver;
    }

    /**
     * 处理 110013 安全策略参数不合法异常，输出 HTTP 400 与统一错误信封。
     */
    @ExceptionHandler(SecurityPolicyOperationException.class)
    public ResponseEntity<ApiResponse<Void>> handleSecurityPolicyOperation(
            SecurityPolicyOperationException exception, HttpServletRequest request) {
        String traceId = TraceContext.current(request);
        return ResponseEntity.status(exception.getHttpStatus())
                .header(TraceContext.HEADER_NAME, traceId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ApiResponse<>(
                        exception.getCode(),
                        exception.getMessage(),
                        null,
                        traceId));
    }

    /**
     * 处理请求体缺失字段、类型错误或非法 JSON，统一返回 100001 并记录修改请求失败审计。
     */
    @ExceptionHandler({
        MethodArgumentNotValidException.class,
        HandlerMethodValidationException.class,
        BindException.class,
        ConstraintViolationException.class,
        HttpMessageNotReadableException.class,
        MissingServletRequestParameterException.class,
        MethodArgumentTypeMismatchException.class
    })
    public ResponseEntity<ApiResponse<Void>> handleInvalidParam(Exception exception, HttpServletRequest request) {
        recordFailureIfPolicyUpdate(request, INVALID_PARAM_REASON);
        String traceId = TraceContext.current(request);
        return ResponseEntity.status(ApiErrorCode.COMMON_INVALID_PARAM.getHttpStatus())
                .header(TraceContext.HEADER_NAME, traceId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(ApiResponse.error(
                        ApiErrorCode.COMMON_INVALID_PARAM,
                        ApiErrorCode.COMMON_INVALID_PARAM.getMessage(),
                        traceId));
    }

    private void recordFailureIfPolicyUpdate(HttpServletRequest request, String failureReason) {
        if (!"PUT".equalsIgnoreCase(request.getMethod())) {
            return;
        }
        Object attribute = request.getAttribute(AuthContext.REQUEST_ATTRIBUTE);
        if (!(attribute instanceof AuthContext context)) {
            return;
        }
        if (Boolean.TRUE.equals(request.getAttribute(SecurityPolicyController.FAILURE_AUDIT_MARKER_ATTRIBUTE))) {
            return;
        }
        request.setAttribute(SecurityPolicyController.FAILURE_AUDIT_MARKER_ATTRIBUTE, Boolean.TRUE);
        auditLogger.recordFailure(
                context,
                clientIpResolver.resolve(request),
                AuditConstants.OPERATION_UPDATE_SECURITY_POLICY,
                failureReason);
    }
}
