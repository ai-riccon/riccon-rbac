package com.riccon.rbac.role.interfaces;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.riccon.rbac.platform.domain.ApiResponse;
import com.riccon.rbac.platform.domain.TraceContext;
import com.riccon.rbac.role.application.RoleOperationException;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 角色管理接口局部异常处理：将 130001 至 130014 角色业务异常转换为统一响应信封并输出契约 HTTP 状态。
 */
@RestControllerAdvice(assignableTypes = RoleController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RoleExceptionHandler {

    @ExceptionHandler(RoleOperationException.class)
    public ResponseEntity<ApiResponse<Void>> handleRoleOperation(
            RoleOperationException exception, HttpServletRequest request) {
        String traceId = TraceContext.current(request);
        return ResponseEntity.status(exception.getHttpStatus())
                .header(TraceContext.HEADER_NAME, traceId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ApiResponse<>(exception.getCode(), exception.getMessage(), null, traceId));
    }
}
