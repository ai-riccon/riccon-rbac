package com.riccon.rbac.auth.interfaces;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.riccon.rbac.auth.application.CaptchaService;
import com.riccon.rbac.auth.application.CaptchaView;
import com.riccon.rbac.auth.application.ForceOfflineService;
import com.riccon.rbac.auth.application.ForceOfflineView;
import com.riccon.rbac.auth.application.LoginService;
import com.riccon.rbac.auth.application.LoginView;
import com.riccon.rbac.auth.application.LogoutService;
import com.riccon.rbac.auth.application.OnlineSessionPageView;
import com.riccon.rbac.auth.application.OnlineSessionService;
import com.riccon.rbac.auth.application.SessionContextService;
import com.riccon.rbac.auth.application.SessionContextView;
import com.riccon.rbac.platform.application.ClientIpResolver;
import com.riccon.rbac.platform.application.IdempotencyResult;
import com.riccon.rbac.platform.domain.ApiResponse;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.platform.domain.TraceContext;
import com.riccon.rbac.platform.interfaces.RequiresPermission;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

/**
 * 认证与会话模块接口入口，提供验证码、登录、退出登录、在线会话、强制下线与会话上下文接口。
 */
@RestController
@RequestMapping("/v1/auth")
public class AuthController {

    private static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";
    private static final String IDEMPOTENT_REPLAY_HEADER = "Idempotent-Replay";
    private static final String PERMISSION_ONLINE_LIST = "sys:session:list";
    private static final String PERMISSION_FORCE_OFFLINE = "sys:session:force-logout";

    private final CaptchaService captchaService;
    private final LoginService loginService;
    private final LogoutService logoutService;
    private final OnlineSessionService onlineSessionService;
    private final ForceOfflineService forceOfflineService;
    private final SessionContextService sessionContextService;
    private final ClientIpResolver clientIpResolver;

    public AuthController(
            CaptchaService captchaService,
            LoginService loginService,
            LogoutService logoutService,
            OnlineSessionService onlineSessionService,
            ForceOfflineService forceOfflineService,
            SessionContextService sessionContextService,
            ClientIpResolver clientIpResolver) {
        this.captchaService = captchaService;
        this.loginService = loginService;
        this.logoutService = logoutService;
        this.onlineSessionService = onlineSessionService;
        this.forceOfflineService = forceOfflineService;
        this.sessionContextService = sessionContextService;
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

    /**
     * 退出登录（API-RBAC-001-03），当前会话立即失效并记录退出登录日志。
     */
    @PostMapping("/logout")
    @RequiresPermission(RequiresPermission.AUTHENTICATED)
    public ApiResponse<Void> logout(
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        logoutService.logout(context, clientIpResolver.resolve(request));
        return ApiResponse.success(null, TraceContext.current(request));
    }

    /**
     * 在线会话列表查询（API-RBAC-001-04），以 Redis 活跃会话索引分页返回。
     */
    @GetMapping("/online-sessions")
    @RequiresPermission(PERMISSION_ONLINE_LIST)
    public ApiResponse<OnlineSessionPage> listOnlineSessions(
            @RequestParam(required = false) String loginAccount,
            @RequestParam(required = false) String sourceIp,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize,
            HttpServletRequest request) {
        OnlineSessionPageView view = onlineSessionService.listOnlineSessions(
                loginAccount, sourceIp, pageNum, pageSize);
        List<OnlineSessionItem> items = view.list().stream()
                .map(item -> new OnlineSessionItem(
                        item.userId(),
                        item.loginAccount(),
                        item.loginTime(),
                        item.lastActiveTime(),
                        item.sourceIp()))
                .toList();
        return ApiResponse.success(new OnlineSessionPage(view.total(), items), TraceContext.current(request));
    }

    /**
     * 按用户强制下线（API-RBAC-001-05），强制要求幂等键并在重放时返回重放响应头。
     */
    @PostMapping("/force-offline")
    @RequiresPermission(PERMISSION_FORCE_OFFLINE)
    public ResponseEntity<ApiResponse<ForceLogoutResult>> forceOfflineUser(
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            @Valid @RequestBody ForceLogoutRequest forceLogoutRequest,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        String sourceIp = clientIpResolver.resolve(request);
        IdempotencyResult<ForceOfflineView> result = forceOfflineService.forceOffline(
                context.userId(),
                context.loginAccount(),
                forceLogoutRequest.userId(),
                idempotencyKey,
                sourceIp);
        ResponseEntity.BodyBuilder builder = ResponseEntity.ok();
        if (result.replay()) {
            builder.header(IDEMPOTENT_REPLAY_HEADER, "true");
        }
        ForceOfflineView view = result.data();
        return builder.body(ApiResponse.success(
                new ForceLogoutResult(view.userId(), view.invalidatedSessionCount()),
                TraceContext.current(request)));
    }

    /**
     * 会话校验与认证上下文解析（API-RBAC-001-09），返回脱敏身份与强制改密/密码过期标记。
     */
    @GetMapping("/session")
    @RequiresPermission(RequiresPermission.AUTHENTICATED)
    public ApiResponse<SessionContext> getSessionContext(
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        SessionContextView view = sessionContextService.getSessionContext(context);
        SessionContext response = new SessionContext(
                view.userId(),
                view.loginAccount(),
                view.realName(),
                view.deptId(),
                view.passwordChangeRequired(),
                view.passwordExpired());
        return ApiResponse.success(response, TraceContext.current(request));
    }
}
