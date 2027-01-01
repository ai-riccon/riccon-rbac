package com.riccon.rbac.platform;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.riccon.rbac.platform.domain.ApiResponse;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.platform.domain.TraceContext;
import com.riccon.rbac.platform.interfaces.RequiresPermission;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 测试域探针控制器，用于验证认证过滤、权限拦截与默认拒绝通道。
 */
@RestController
@RequestMapping("/v1/platform-probe")
public class PlatformProbeController {

    @GetMapping("/query")
    @RequiresPermission("sys:test:query")
    public ApiResponse<Map<String, Object>> query(
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context, HttpServletRequest request) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("userId", String.valueOf(context.userId()));
        data.put("loginAccount", context.loginAccount());
        return ApiResponse.success(data, TraceContext.current(request));
    }

    @PostMapping("/write")
    @RequiresPermission("sys:test:write")
    public ApiResponse<Map<String, Object>> write(
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context, HttpServletRequest request) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("userId", String.valueOf(context.userId()));
        data.put("written", true);
        return ApiResponse.success(data, TraceContext.current(request));
    }

    @GetMapping("/no-permission-annotation")
    public ApiResponse<Map<String, Object>> noAnnotation(HttpServletRequest request) {
        return ApiResponse.success(Map.of("ok", true), TraceContext.current(request));
    }
}
