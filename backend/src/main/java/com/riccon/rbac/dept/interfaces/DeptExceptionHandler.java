package com.riccon.rbac.dept.interfaces;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.riccon.rbac.dept.application.DeptOperationException;
import com.riccon.rbac.platform.domain.ApiResponse;
import com.riccon.rbac.platform.domain.TraceContext;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 部门管理接口局部异常处理器：将 150001 至 150009 领域规则异常转换为统一响应信封并保留 HTTP 状态。
 */
@RestControllerAdvice(assignableTypes = DeptController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class DeptExceptionHandler {

    /**
     * 处理部门领域规则异常，输出 code/message/data=null/traceId 与对应 HTTP 状态码。
     *
     * @param exception 部门规则异常
     * @param request 当前 HTTP 请求
     * @return 统一错误响应
     */
    @ExceptionHandler(DeptOperationException.class)
    public ResponseEntity<ApiResponse<Void>> handleDeptOperation(
            DeptOperationException exception, HttpServletRequest request) {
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
}
