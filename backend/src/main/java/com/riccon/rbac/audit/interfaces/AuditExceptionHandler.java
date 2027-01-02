package com.riccon.rbac.audit.interfaces;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.riccon.rbac.audit.domain.AuditOperationException;
import com.riccon.rbac.platform.domain.ApiResponse;
import com.riccon.rbac.platform.domain.TraceContext;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 审计模块接口异常处理器：将 100001/170001/170002 审计业务异常转换为统一响应信封并保留 HTTP 状态。
 */
@RestControllerAdvice(assignableTypes = AuditController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class AuditExceptionHandler {

    /** 处理审计参数/时间范围/分页游标异常，输出 code/message/data=null/traceId。 */
    @ExceptionHandler(AuditOperationException.class)
    public ResponseEntity<ApiResponse<Void>> handleAuditOperation(
            AuditOperationException exception, HttpServletRequest request) {
        String traceId = TraceContext.current(request);
        return ResponseEntity.status(exception.getHttpStatus())
                .header(TraceContext.HEADER_NAME, traceId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ApiResponse<>(exception.getCode(), exception.getMessage(), null, traceId));
    }
}
