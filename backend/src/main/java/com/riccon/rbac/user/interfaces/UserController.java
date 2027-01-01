package com.riccon.rbac.user.interfaces;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.riccon.rbac.platform.application.ClientIpResolver;
import com.riccon.rbac.platform.application.IdempotencyResult;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.ApiResponse;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.platform.domain.BusinessException;
import com.riccon.rbac.platform.domain.TraceContext;
import com.riccon.rbac.platform.interfaces.RequiresPermission;
import com.riccon.rbac.user.application.UserFullInfoService;
import com.riccon.rbac.user.application.UserFullInfoView;
import com.riccon.rbac.user.application.UserIdVersionView;
import com.riccon.rbac.user.application.UserItemView;
import com.riccon.rbac.user.application.UserLifecycleService;
import com.riccon.rbac.user.application.UserSecurityLifecycleService;
import com.riccon.rbac.user.application.UserManagementQueryService;
import com.riccon.rbac.user.application.UserPageView;
import com.riccon.rbac.user.application.UserStatusView;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 用户管理接口入口：API-RBAC-002-01 至 08；权限与数据范围在应用服务层实现并记录失败审计。
 */
@RestController
@RequestMapping("/v1/users")
public class UserController {

    private static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";
    private static final String IDEMPOTENT_REPLAY_HEADER = "Idempotent-Replay";

    private final UserManagementQueryService queryService;
    private final UserLifecycleService lifecycleService;
    private final UserSecurityLifecycleService securityLifecycleService;
    private final UserFullInfoService fullInfoService;
    private final ClientIpResolver clientIpResolver;

    public UserController(
            UserManagementQueryService queryService,
            UserLifecycleService lifecycleService,
            UserSecurityLifecycleService securityLifecycleService,
            UserFullInfoService fullInfoService,
            ClientIpResolver clientIpResolver) {
        this.queryService = queryService;
        this.lifecycleService = lifecycleService;
        this.securityLifecycleService = securityLifecycleService;
        this.fullInfoService = fullInfoService;
        this.clientIpResolver = clientIpResolver;
    }

    @GetMapping
    @RequiresPermission(RequiresPermission.AUTHENTICATED)
    public ApiResponse<UserPageResponse> listUsers(
            @RequestParam(value = "loginAccount", required = false) String loginAccount,
            @RequestParam(value = "realName", required = false) String realName,
            @RequestParam(value = "deptId", required = false) String deptId,
            @RequestParam(value = "enableStatus", required = false) String enableStatus,
            @RequestParam(value = "pageNum", required = false) String pageNum,
            @RequestParam(value = "pageSize", required = false) String pageSize,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        UserPageView view = queryService.listUsers(
                context, clientIpResolver.resolve(request), loginAccount, realName, deptId,
                enableStatus, pageNum, pageSize);
        return ApiResponse.success(toPageResponse(view), TraceContext.current(request));
    }

    @GetMapping("/{userId}")
    @RequiresPermission(RequiresPermission.AUTHENTICATED)
    public ApiResponse<UserItemResponse> getUserDetail(
            @PathVariable("userId") String userId,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        UserItemView view = queryService.getUserDetail(
                context, clientIpResolver.resolve(request), userId);
        return ApiResponse.success(toItemResponse(view), TraceContext.current(request));
    }

    @PostMapping
    @RequiresPermission(RequiresPermission.AUTHENTICATED)
    public ResponseEntity<ApiResponse<UserIdVersionResponse>> createUser(
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            @RequestBody(required = false) CreateUserRequest body,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        if (body == null) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        IdempotencyResult<UserIdVersionView> result = lifecycleService.createUser(
                context, clientIpResolver.resolve(request), body.loginAccount(), body.realName(),
                body.deptId(), body.roleIds(), body.initialPassword(), idempotencyKey);
        return toIdVersionResponse(result, request);
    }

    @PutMapping("/{userId}")
    @RequiresPermission(RequiresPermission.AUTHENTICATED)
    public ResponseEntity<ApiResponse<UserIdVersionResponse>> updateUser(
            @PathVariable("userId") String userId,
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            @RequestBody(required = false) UpdateUserRequest body,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        if (body == null) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        IdempotencyResult<UserIdVersionView> result = lifecycleService.updateUser(
                context, clientIpResolver.resolve(request), userId, body.loginAccount(), body.realName(),
                body.deptId(), body.roleIds(), body.enableStatus(), body.version(), idempotencyKey);
        return toIdVersionResponse(result, request);
    }

    @PutMapping("/{userId}/status")
    @RequiresPermission(RequiresPermission.AUTHENTICATED)
    public ResponseEntity<ApiResponse<UserStatusResultResponse>> updateUserStatus(
            @PathVariable("userId") String userId,
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            @RequestBody(required = false) UpdateUserStatusRequest body,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        if (body == null) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        IdempotencyResult<UserStatusView> result = securityLifecycleService.updateUserStatus(
                context, clientIpResolver.resolve(request), userId, body.enableStatus(),
                body.version(), idempotencyKey);
        ResponseEntity.BodyBuilder builder = ResponseEntity.ok();
        if (result.replay()) {
            builder.header(IDEMPOTENT_REPLAY_HEADER, "true");
        }
        UserStatusView view = result.data();
        return builder.body(ApiResponse.success(
                new UserStatusResultResponse(view.userId(), view.enableStatus(), view.version()),
                TraceContext.current(request)));
    }

    @PostMapping("/{userId}/password-reset")
    @RequiresPermission(RequiresPermission.AUTHENTICATED)
    public ResponseEntity<ApiResponse<UserIdVersionResponse>> resetUserPassword(
            @PathVariable("userId") String userId,
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            @RequestBody(required = false) ResetUserPasswordRequest body,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        if (body == null) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        IdempotencyResult<UserIdVersionView> result = securityLifecycleService.resetUserPassword(
                context, clientIpResolver.resolve(request), userId, body.newPassword(),
                body.version(), idempotencyKey);
        return toIdVersionResponse(result, request);
    }

    @DeleteMapping("/{userId}")
    @RequiresPermission(RequiresPermission.AUTHENTICATED)
    public ResponseEntity<ApiResponse<Void>> deleteUser(
            @PathVariable("userId") String userId,
            @RequestParam(value = "version", required = false) String version,
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        IdempotencyResult<Void> result = securityLifecycleService.deleteUser(
                context, clientIpResolver.resolve(request), userId, version, idempotencyKey);
        ResponseEntity.BodyBuilder builder = ResponseEntity.ok();
        if (result.replay()) {
            builder.header(IDEMPOTENT_REPLAY_HEADER, "true");
        }
        return builder.body(ApiResponse.success(null, TraceContext.current(request)));
    }

    @PostMapping("/{userId}/full-info")
    @RequiresPermission(RequiresPermission.AUTHENTICATED)
    public ApiResponse<UserFullInfoResponse> getUserFullInfo(
            @PathVariable("userId") String userId,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        UserFullInfoView view = fullInfoService.viewFullInfo(
                context, clientIpResolver.resolve(request), userId);
        return ApiResponse.success(
                new UserFullInfoResponse(view.userId(), view.loginAccount(), view.realName()),
                TraceContext.current(request));
    }

    private ResponseEntity<ApiResponse<UserIdVersionResponse>> toIdVersionResponse(
            IdempotencyResult<UserIdVersionView> result, HttpServletRequest request) {
        ResponseEntity.BodyBuilder builder = ResponseEntity.ok();
        if (result.replay()) {
            builder.header(IDEMPOTENT_REPLAY_HEADER, "true");
        }
        UserIdVersionView view = result.data();
        return builder.body(ApiResponse.success(
                new UserIdVersionResponse(view.userId(), view.version()), TraceContext.current(request)));
    }

    private UserPageResponse toPageResponse(UserPageView view) {
        List<UserItemResponse> items = view.list().stream().map(this::toItemResponse).toList();
        return new UserPageResponse(view.total(), items);
    }

    private UserItemResponse toItemResponse(UserItemView view) {
        List<UserRoleRefResponse> roles = view.roles().stream()
                .map(role -> new UserRoleRefResponse(role.roleId(), role.roleName()))
                .toList();
        return new UserItemResponse(
                view.userId(), view.loginAccount(), view.realName(), view.deptId(), view.deptName(),
                roles, view.enableStatus(), view.isInitialAdmin(), view.version(),
                view.createTime(), view.updateTime());
    }
}
