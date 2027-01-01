package com.riccon.rbac.platform.interfaces;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.ApiResponse;
import com.riccon.rbac.platform.domain.BusinessException;
import com.riccon.rbac.platform.domain.TraceContext;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

/**
 * 统一异常处理器：业务异常按六位错误码转换，参数异常返回 100001，未知异常返回 100500。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusiness(
            BusinessException exception, HttpServletRequest request) {
        ApiErrorCode errorCode = exception.getErrorCode();
        String message = exception.getMessage() == null || exception.getMessage().isBlank()
                ? errorCode.getMessage()
                : exception.getMessage();
        return errorResponse(errorCode, message, request);
    }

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
        return errorResponse(ApiErrorCode.COMMON_INVALID_PARAM, ApiErrorCode.COMMON_INVALID_PARAM.getMessage(), request);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNotFound(HttpServletRequest request) {
        return errorResponse(ApiErrorCode.COMMON_NOT_FOUND, ApiErrorCode.COMMON_NOT_FOUND.getMessage(), request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception exception, HttpServletRequest request) {
        String traceId = TraceContext.current(request);
        LOGGER.error("未预期系统异常 traceId={}", traceId, exception);
        return ResponseEntity.status(ApiErrorCode.COMMON_INTERNAL_ERROR.getHttpStatus())
                .header(TraceContext.HEADER_NAME, traceId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(ApiResponse.error(
                        ApiErrorCode.COMMON_INTERNAL_ERROR,
                        ApiErrorCode.COMMON_INTERNAL_ERROR.getMessage(),
                        traceId));
    }

    private ResponseEntity<ApiResponse<Void>> errorResponse(
            ApiErrorCode errorCode, String message, HttpServletRequest request) {
        String traceId = TraceContext.current(request);
        return ResponseEntity.status(errorCode.getHttpStatus())
                .header(TraceContext.HEADER_NAME, traceId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(ApiResponse.error(errorCode, message, traceId));
    }
}
