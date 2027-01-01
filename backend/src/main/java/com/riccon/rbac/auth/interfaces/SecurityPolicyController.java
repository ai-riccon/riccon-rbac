package com.riccon.rbac.auth.interfaces;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.riccon.rbac.auth.application.SecurityPolicyService;
import com.riccon.rbac.auth.application.SecurityPolicyView;
import com.riccon.rbac.platform.application.ClientIpResolver;
import com.riccon.rbac.platform.application.IdempotencyResult;
import com.riccon.rbac.platform.domain.ApiResponse;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.platform.domain.TraceContext;
import com.riccon.rbac.platform.interfaces.RequiresPermission;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

/**
 * 安全策略接口入口：提供查询（API-RBAC-001-06）与修改（API-RBAC-001-07），
 * 保留 sys:security-policy:view/update 权限注解做纵深防御，具体权限拒绝的失败审计由
 * SecurityPolicyAuthorizationInterceptor 在最高优先级先行校验并记录。
 */
@RestController
@RequestMapping("/v1/auth")
public class SecurityPolicyController {

    private static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";
    private static final String IDEMPOTENT_REPLAY_HEADER = "Idempotent-Replay";

    static final String FAILURE_AUDIT_MARKER_ATTRIBUTE = "riccon.security-policy.failure-audited";

    private final SecurityPolicyService securityPolicyService;
    private final ClientIpResolver clientIpResolver;

    public SecurityPolicyController(
            SecurityPolicyService securityPolicyService, ClientIpResolver clientIpResolver) {
        this.securityPolicyService = securityPolicyService;
        this.clientIpResolver = clientIpResolver;
    }

    /**
     * 查询安全策略 9 项当前值与 version（API-RBAC-001-06），需要 sys:security-policy:view 权限。
     */
    @GetMapping("/security-policy")
    @RequiresPermission(SecurityPolicyAuthorizationInterceptor.PERMISSION_VIEW)
    public ApiResponse<SecurityPolicyResponse> getSecurityPolicy(HttpServletRequest request) {
        SecurityPolicyView view = securityPolicyService.getSecurityPolicy();
        return ApiResponse.success(SecurityPolicyResponse.from(view), TraceContext.current(request));
    }

    /**
     * 修改安全策略（API-RBAC-001-07）：需要 sys:security-policy:update 权限与 Idempotency-Key 请求头。
     */
    @PutMapping("/security-policy")
    @RequiresPermission(SecurityPolicyAuthorizationInterceptor.PERMISSION_UPDATE)
    public ResponseEntity<ApiResponse<SecurityPolicyResponse>> updateSecurityPolicy(
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            @Valid @RequestBody UpdateSecurityPolicyRequest updateRequest,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        IdempotencyResult<SecurityPolicyView> result;
        try {
            SecurityPolicyService.SecurityPolicyUpdateCommand command =
                    new SecurityPolicyService.SecurityPolicyUpdateCommand(
                            updateRequest.passwordMinLength(),
                            updateRequest.passwordMaxLength(),
                            updateRequest.passwordRequiredCategories(),
                            updateRequest.passwordExpireDays(),
                            updateRequest.sessionIdleMinutes(),
                            updateRequest.sessionAbsoluteHours(),
                            updateRequest.captchaExpireMinutes(),
                            updateRequest.loginFailThreshold(),
                            updateRequest.loginLockMinutes(),
                            updateRequest.version());
            result = securityPolicyService.updateSecurityPolicy(
                    context,
                    clientIpResolver.resolve(request),
                    command,
                    idempotencyKey);
        } catch (RuntimeException exception) {
            request.setAttribute(FAILURE_AUDIT_MARKER_ATTRIBUTE, Boolean.TRUE);
            throw exception;
        }
        ResponseEntity.BodyBuilder builder = ResponseEntity.ok();
        if (result.replay()) {
            builder.header(IDEMPOTENT_REPLAY_HEADER, "true");
        }
        return builder.body(ApiResponse.success(
                SecurityPolicyResponse.from(result.data()), TraceContext.current(request)));
    }
}
