package com.riccon.rbac.platform.domain;

import java.util.UUID;

import jakarta.servlet.http.HttpServletRequest;

import org.slf4j.MDC;

/**
 * 链路追踪标识上下文，统一约定请求属性、MDC 键与响应头名称。
 */
public final class TraceContext {

    public static final String MDC_KEY = "traceId";
    public static final String REQUEST_ATTRIBUTE = "riccon.traceId";
    public static final String HEADER_NAME = "X-Trace-Id";
    public static final int MAX_LENGTH = 64;

    private TraceContext() {
    }

    public static String newTraceId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    public static String current(HttpServletRequest request) {
        Object attribute = request.getAttribute(REQUEST_ATTRIBUTE);
        if (attribute instanceof String value && !value.isBlank()) {
            return value;
        }
        String mdcValue = MDC.get(MDC_KEY);
        if (mdcValue != null && !mdcValue.isBlank()) {
            return mdcValue;
        }
        return newTraceId();
    }
}
