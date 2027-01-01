package com.riccon.rbac.platform.application;

import org.springframework.stereotype.Component;

import com.riccon.rbac.platform.config.PlatformProperties;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 来源地址解析器，仅在配置启用可信代理时读取 X-Forwarded-For 首段。
 */
@Component
public class ClientIpResolver {

    private static final int MAX_IP_LENGTH = 64;
    private static final String UNKNOWN_IP = "unknown";

    private final PlatformProperties properties;

    public ClientIpResolver(PlatformProperties properties) {
        this.properties = properties;
    }

    /**
     * 解析当前请求来源地址，结果长度不超过 64 字符。
     */
    public String resolve(HttpServletRequest request) {
        String sourceIp = resolveRaw(request);
        if (sourceIp == null || sourceIp.isBlank()) {
            return UNKNOWN_IP;
        }
        String trimmed = sourceIp.trim();
        return trimmed.length() <= MAX_IP_LENGTH ? trimmed : trimmed.substring(0, MAX_IP_LENGTH);
    }

    private String resolveRaw(HttpServletRequest request) {
        if (properties.isTrustedProxyEnabled()) {
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                int commaIndex = forwarded.indexOf(',');
                return commaIndex > 0 ? forwarded.substring(0, commaIndex) : forwarded;
            }
        }
        return request.getRemoteAddr();
    }
}
