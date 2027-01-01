package com.riccon.rbac.auth.interfaces;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.riccon.rbac.auth.application.PasswordChangeService;
import com.riccon.rbac.platform.application.ClientIpResolver;
import com.riccon.rbac.platform.application.IdempotencyResult;
import com.riccon.rbac.platform.domain.ApiResponse;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.platform.domain.TraceContext;
import com.riccon.rbac.platform.interfaces.RequiresPermission;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

/**
 * 修改本人密码接口入口（API-RBAC-001-08）：要求有效登录会话与 Idempotency-Key，
 * 成功响应 data=null，重放首次响应时返回 Idempotent-Replay: true。
 */
@RestController
@RequestMapping("/v1/auth")
public class ChangePasswordController {

    private static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";
    private static final String IDEMPOTENT_REPLAY_HEADER = "Idempotent-Replay";

    private final PasswordChangeService passwordChangeService;
    private final ClientIpResolver clientIpResolver;

    public ChangePasswordController(
            PasswordChangeService passwordChangeService, ClientIpResolver clientIpResolver) {
        this.passwordChangeService = passwordChangeService;
        this.clientIpResolver = clientIpResolver;
    }

    /**
     * 修改当前认证用户本人密码，强制改密与密码过期状态下仍允许调用。
     */
    @PostMapping("/password/change")
    @RequiresPermission(RequiresPermission.AUTHENTICATED)
    public ResponseEntity<ApiResponse<Void>> changeOwnPassword(
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            @Valid @RequestBody ChangePasswordRequest requestBody,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        IdempotencyResult<Void> result = passwordChangeService.changeOwnPassword(
                context,
                clientIpResolver.resolve(request),
                requestBody.oldPassword(),
                requestBody.newPassword(),
                requestBody.confirmPassword(),
                idempotencyKey);
        ResponseEntity.BodyBuilder builder = ResponseEntity.ok();
        if (result.replay()) {
            builder.header(IDEMPOTENT_REPLAY_HEADER, "true");
        }
        return builder.body(ApiResponse.success(null, TraceContext.current(request)));
    }
}
