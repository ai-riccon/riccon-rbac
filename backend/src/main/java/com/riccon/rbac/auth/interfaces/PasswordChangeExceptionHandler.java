package com.riccon.rbac.auth.interfaces;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.riccon.rbac.auth.application.PasswordChangeOperationException;
import com.riccon.rbac.platform.domain.ApiResponse;
import com.riccon.rbac.platform.domain.TraceContext;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 修改本人密码接口局部异常处理：将 110011 原密码不正确与 110012 两次输入的新密码不一致
 * 转换为 HTTP 400 统一错误信封（平台错误码枚举不含这两项，仅在 auth 写域内局部适配）。
 */
@RestControllerAdvice(assignableTypes = ChangePasswordController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class PasswordChangeExceptionHandler {

    @ExceptionHandler(PasswordChangeOperationException.class)
    public ResponseEntity<ApiResponse<Void>> handlePasswordChangeOperation(
            PasswordChangeOperationException exception, HttpServletRequest request) {
        String traceId = TraceContext.current(request);
        return ResponseEntity.status(exception.getHttpStatus())
                .header(TraceContext.HEADER_NAME, traceId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ApiResponse<>(exception.getCode(), exception.getMessage(), null, traceId));
    }
}
