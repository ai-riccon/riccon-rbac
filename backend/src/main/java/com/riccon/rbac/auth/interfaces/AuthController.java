package com.riccon.rbac.auth.interfaces;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.riccon.rbac.auth.application.CaptchaService;
import com.riccon.rbac.auth.application.CaptchaView;
import com.riccon.rbac.auth.application.LoginService;
import com.riccon.rbac.auth.application.LoginView;
import com.riccon.rbac.platform.application.ClientIpResolver;
import com.riccon.rbac.platform.domain.ApiResponse;
import com.riccon.rbac.platform.domain.TraceContext;
import com.riccon.rbac.platform.interfaces.RequiresPermission;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

/**
 * 认证与会话模块接口入口，本任务提供验证码生成与登录认证接口。
 */
@RestController
@RequestMapping("/v1/auth")
public class AuthController {

    private final CaptchaService captchaService;
    private final LoginService loginService;
    private final ClientIpResolver clientIpResolver;

    public AuthController(
            CaptchaService captchaService, LoginService loginService, ClientIpResolver clientIpResolver) {
        this.captchaService = captchaService;
        this.loginService = loginService;
        this.clientIpResolver = clientIpResolver;
    }

    /**
     * 生成一次性图形验证码（API-RBAC-001-01），公开入口但受来源地址限流。
     */
    @PostMapping("/captcha")
    @RequiresPermission(RequiresPermission.PUBLIC)
    public ApiResponse<CaptchaResponse> createCaptcha(HttpServletRequest request) {
        String sourceIp = clientIpResolver.resolve(request);
        CaptchaView view = captchaService.createCaptcha(sourceIp);
        CaptchaResponse response = new CaptchaResponse(
                view.captchaId(), view.imageBase64(), view.expireSeconds());
        return ApiResponse.success(response, TraceContext.current(request));
    }

    /**
     * 登录认证（API-RBAC-001-02），公开入口并执行频率限制与一次性验证码校验。
     */
    @PostMapping("/login")
    @RequiresPermission(RequiresPermission.PUBLIC)
    public ApiResponse<LoginResponse> login(
            @Valid @RequestBody LoginRequest loginRequest, HttpServletRequest request) {
        String sourceIp = clientIpResolver.resolve(request);
        LoginView view = loginService.login(
                loginRequest.loginAccount(),
                loginRequest.password(),
                loginRequest.captchaId(),
                loginRequest.captchaCode(),
                sourceIp);
        LoginResponse response = new LoginResponse(
                view.token(),
                view.expiresAt(),
                view.passwordChangeRequired(),
                view.passwordExpired(),
                new LoginUser(
                        view.user().userId(),
                        view.user().loginAccount(),
                        view.user().realName(),
                        view.user().deptId()));
        return ApiResponse.success(response, TraceContext.current(request));
    }
}
