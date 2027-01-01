package com.riccon.rbac.menu.interfaces;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.riccon.rbac.menu.application.MenuOperationException;
import com.riccon.rbac.platform.domain.ApiResponse;
import com.riccon.rbac.platform.domain.TraceContext;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 菜单管理接口局部异常处理：将 140001 至 140012 菜单业务异常转换为统一响应信封并输出契约 HTTP 状态。
 */
@RestControllerAdvice(assignableTypes = MenuController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class MenuExceptionHandler {

    /**
     * 处理菜单业务操作异常，输出 code/message/data=null/traceId 与对应 HTTP 状态码。
     *
     * @param exception 菜单业务操作异常
     * @param request 当前 HTTP 请求
     * @return 统一错误响应
     */
    @ExceptionHandler(MenuOperationException.class)
    public ResponseEntity<ApiResponse<Void>> handleMenuOperation(
            MenuOperationException exception, HttpServletRequest request) {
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
