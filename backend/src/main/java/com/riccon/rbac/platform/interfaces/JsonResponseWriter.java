package com.riccon.rbac.platform.interfaces;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.ApiResponse;
import com.riccon.rbac.platform.domain.TraceContext;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.ObjectMapper;

/**
 * 过滤链与拦截器统一的 JSON 错误响应写出器，避免暴露默认 HTML 错误页。
 */
@Component
public class JsonResponseWriter {

    private final ObjectMapper objectMapper;

    public JsonResponseWriter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * 将统一错误信封写入响应并设置状态码、字符集与追踪响应头。
     */
    public void writeError(
            HttpServletRequest request,
            HttpServletResponse response,
            ApiErrorCode errorCode,
            String message)
            throws IOException {
        String traceId = TraceContext.current(request);
        response.setStatus(errorCode.getHttpStatus());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setHeader(TraceContext.HEADER_NAME, traceId);
        String body = objectMapper.writeValueAsString(ApiResponse.error(errorCode, message, traceId));
        response.getWriter().write(body);
        response.getWriter().flush();
    }
}
