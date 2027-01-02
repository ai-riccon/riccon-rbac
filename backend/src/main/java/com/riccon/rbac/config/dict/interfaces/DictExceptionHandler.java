package com.riccon.rbac.config.dict.interfaces;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.riccon.rbac.config.dict.application.DictOperationException;
import com.riccon.rbac.platform.domain.ApiResponse;
import com.riccon.rbac.platform.domain.TraceContext;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 字典接口局部异常处理器：将 160001 至 160008、160014 业务异常转换为统一响应信封并保留约定 HTTP 状态。
 */
@RestControllerAdvice(assignableTypes = DictController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class DictExceptionHandler {

    @ExceptionHandler(DictOperationException.class)
    public ResponseEntity<ApiResponse<Void>> handleDictOperation(
            DictOperationException exception, HttpServletRequest request) {
        String traceId = TraceContext.current(request);
        return ResponseEntity.status(exception.getHttpStatus())
                .header(TraceContext.HEADER_NAME, traceId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ApiResponse<>(exception.getCode(), exception.getMessage(), null, traceId));
    }
}
