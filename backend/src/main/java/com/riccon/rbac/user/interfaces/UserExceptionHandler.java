package com.riccon.rbac.user.interfaces;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.riccon.rbac.platform.domain.ApiResponse;
import com.riccon.rbac.platform.domain.TraceContext;
import com.riccon.rbac.user.application.UserOperationException;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 用户管理接口局部异常处理：将 120001 至 120009 业务异常转换为统一响应信封。
 */
@RestControllerAdvice(assignableTypes = UserController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class UserExceptionHandler {

    @ExceptionHandler(UserOperationException.class)
    public ResponseEntity<ApiResponse<Void>> handleUserOperation(
            UserOperationException exception, HttpServletRequest request) {
        String traceId = TraceContext.current(request);
        return ResponseEntity.status(exception.getHttpStatus())
                .header(TraceContext.HEADER_NAME, traceId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ApiResponse<>(exception.getCode(), exception.getMessage(), null, traceId));
    }
}
