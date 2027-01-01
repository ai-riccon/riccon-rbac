package com.riccon.rbac.role.interfaces;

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
import com.riccon.rbac.role.application.RoleAuthorizationService;
import com.riccon.rbac.role.application.RoleDataScopeView;
import com.riccon.rbac.role.application.RoleDetailView;
import com.riccon.rbac.role.application.RoleIdVersionView;
import com.riccon.rbac.role.application.RoleItemView;
import com.riccon.rbac.role.application.RoleLifecycleService;
import com.riccon.rbac.role.application.RolePageView;
import com.riccon.rbac.role.application.RoleQueryService;
import com.riccon.rbac.role.application.RoleStatusView;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 角色管理接口入口：API-RBAC-003-01 至 08 角色查询、新增、编辑、权限项分配、数据范围、启停与删除。
 */
@RestController
@RequestMapping("/v1/roles")
public class RoleController {

    private static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";
    private static final String IDEMPOTENT_REPLAY_HEADER = "Idempotent-Replay";
    private static final String PERMISSION_LIST = "sys:role:list";
    private static final String PERMISSION_CREATE = "sys:role:create";
    private static final String PERMISSION_UPDATE = "sys:role:update";
    private static final String PERMISSION_ASSIGN = "sys:role:assign-permissions";
    private static final String PERMISSION_DATA_SCOPE = "sys:role:data-scope";
    private static final String PERMISSION_STATUS = "sys:role:status";
    private static final String PERMISSION_DELETE = "sys:role:delete";

    private final RoleQueryService roleQueryService;
    private final RoleLifecycleService roleLifecycleService;
    private final RoleAuthorizationService roleAuthorizationService;
    private final ClientIpResolver clientIpResolver;

    public RoleController(
            RoleQueryService roleQueryService,
            RoleLifecycleService roleLifecycleService,
            RoleAuthorizationService roleAuthorizationService,
            ClientIpResolver clientIpResolver) {
        this.roleQueryService = roleQueryService;
        this.roleLifecycleService = roleLifecycleService;
        this.roleAuthorizationService = roleAuthorizationService;
        this.clientIpResolver = clientIpResolver;
    }

    @GetMapping
    @RequiresPermission(PERMISSION_LIST)
    public ApiResponse<RolePageResponse> listRoles(
            @RequestParam(value = "roleName", required = false) String roleName,
            @RequestParam(value = "roleCode", required = false) String roleCode,
            @RequestParam(value = "enableStatus", required = false) String enableStatus,
            @RequestParam(value = "pageNum", required = false) Integer pageNum,
            @RequestParam(value = "pageSize", required = false) Integer pageSize,
            HttpServletRequest request) {
        RolePageView view = roleQueryService.listRoles(
                roleName, roleCode, enableStatus, pageNum, pageSize);
        return ApiResponse.success(new RolePageResponse(
                view.total(), view.list().stream().map(this::toItemResponse).toList()), TraceContext.current(request));
    }

    @GetMapping("/{roleId}")
    @RequiresPermission(PERMISSION_LIST)
    public ApiResponse<RoleDetailResponse> getRoleDetail(
            @PathVariable("roleId") String roleId, HttpServletRequest request) {
        return ApiResponse.success(toDetailResponse(roleQueryService.getRoleDetail(roleId)),
                TraceContext.current(request));
    }

    @PostMapping
    @RequiresPermission(PERMISSION_CREATE)
    public ResponseEntity<ApiResponse<RoleIdVersionResponse>> createRole(
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            @RequestBody CreateRoleRequest createRoleRequest,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        if (createRoleRequest == null) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        IdempotencyResult<RoleIdVersionView> result = roleLifecycleService.createRole(
                context,
                clientIpResolver.resolve(request),
                createRoleRequest.roleName(),
                createRoleRequest.roleCode(),
                createRoleRequest.enableStatus(),
                createRoleRequest.dataScopeType(),
                createRoleRequest.customDeptIds(),
                createRoleRequest.remark(),
                createRoleRequest.menuIds(),
                idempotencyKey);
        return toIdVersionResponse(result, request);
    }

    @PutMapping("/{roleId}")
    @RequiresPermission(PERMISSION_UPDATE)
    public ResponseEntity<ApiResponse<RoleIdVersionResponse>> updateRole(
            @PathVariable("roleId") String roleId,
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            @RequestBody UpdateRoleRequest updateRoleRequest,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        if (updateRoleRequest == null) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        IdempotencyResult<RoleIdVersionView> result = roleLifecycleService.updateRole(
                context,
                clientIpResolver.resolve(request),
                roleId,
                updateRoleRequest.roleName(),
                updateRoleRequest.roleCode(),
                updateRoleRequest.remark(),
                updateRoleRequest.version(),
                idempotencyKey);
        return toIdVersionResponse(result, request);
    }

    @PutMapping("/{roleId}/menus")
    @RequiresPermission(PERMISSION_ASSIGN)
    public ResponseEntity<ApiResponse<RoleIdVersionResponse>> assignRoleMenus(
            @PathVariable("roleId") String roleId,
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            @RequestBody AssignRoleMenusRequest assignRoleMenusRequest,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        if (assignRoleMenusRequest == null) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        IdempotencyResult<RoleIdVersionView> result = roleAuthorizationService.assignRoleMenus(
                context,
                clientIpResolver.resolve(request),
                roleId,
                assignRoleMenusRequest.menuIds(),
                assignRoleMenusRequest.version(),
                idempotencyKey);
        return toIdVersionResponse(result, request);
    }

    @PutMapping("/{roleId}/data-scope")
    @RequiresPermission(PERMISSION_DATA_SCOPE)
    public ResponseEntity<ApiResponse<RoleDataScopeResultResponse>> updateRoleDataScope(
            @PathVariable("roleId") String roleId,
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            @RequestBody UpdateRoleDataScopeRequest updateRequest,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        if (updateRequest == null) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        IdempotencyResult<RoleDataScopeView> result = roleAuthorizationService.updateRoleDataScope(
                context,
                clientIpResolver.resolve(request),
                roleId,
                updateRequest.dataScopeType(),
                updateRequest.customDeptIds(),
                updateRequest.version(),
                idempotencyKey);
        ResponseEntity.BodyBuilder builder = ResponseEntity.ok();
        if (result.replay()) {
            builder.header(IDEMPOTENT_REPLAY_HEADER, "true");
        }
        RoleDataScopeView view = result.data();
        return builder.body(ApiResponse.success(
                new RoleDataScopeResultResponse(
                        view.roleId(), view.dataScopeType(), view.customDeptIds(), view.version()),
                TraceContext.current(request)));
    }

    @PutMapping("/{roleId}/status")
    @RequiresPermission(PERMISSION_STATUS)
    public ResponseEntity<ApiResponse<RoleStatusResultResponse>> updateRoleStatus(
            @PathVariable("roleId") String roleId,
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            @RequestBody UpdateRoleStatusRequest updateRequest,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        if (updateRequest == null) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        IdempotencyResult<RoleStatusView> result = roleLifecycleService.updateRoleStatus(
                context,
                clientIpResolver.resolve(request),
                roleId,
                updateRequest.enableStatus(),
                updateRequest.version(),
                idempotencyKey);
        ResponseEntity.BodyBuilder builder = ResponseEntity.ok();
        if (result.replay()) {
            builder.header(IDEMPOTENT_REPLAY_HEADER, "true");
        }
        RoleStatusView view = result.data();
        return builder.body(ApiResponse.success(
                new RoleStatusResultResponse(view.roleId(), view.enableStatus(), view.version()),
                TraceContext.current(request)));
    }

    @DeleteMapping("/{roleId}")
    @RequiresPermission(PERMISSION_DELETE)
    public ResponseEntity<ApiResponse<Void>> deleteRole(
            @PathVariable("roleId") String roleId,
            @RequestParam(value = "version", required = false) String version,
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        IdempotencyResult<Void> result = roleLifecycleService.deleteRole(
                context,
                clientIpResolver.resolve(request),
                roleId,
                version,
                idempotencyKey);
        ResponseEntity.BodyBuilder builder = ResponseEntity.ok();
        if (result.replay()) {
            builder.header(IDEMPOTENT_REPLAY_HEADER, "true");
        }
        return builder.body(ApiResponse.success(null, TraceContext.current(request)));
    }

    private ResponseEntity<ApiResponse<RoleIdVersionResponse>> toIdVersionResponse(
            IdempotencyResult<RoleIdVersionView> result, HttpServletRequest request) {
        ResponseEntity.BodyBuilder builder = ResponseEntity.ok();
        if (result.replay()) {
            builder.header(IDEMPOTENT_REPLAY_HEADER, "true");
        }
        RoleIdVersionView view = result.data();
        return builder.body(ApiResponse.success(
                new RoleIdVersionResponse(view.roleId(), view.version()), TraceContext.current(request)));
    }

    private RoleItemResponse toItemResponse(RoleItemView view) {
        return new RoleItemResponse(
                view.roleId(), view.roleName(), view.roleCode(), view.enableStatus(),
                view.dataScopeType(), view.customDeptIds(), view.remark(), view.isBuiltin(),
                view.userCount(), view.version());
    }

    private RoleDetailResponse toDetailResponse(RoleDetailView view) {
        return new RoleDetailResponse(
                view.roleId(), view.roleName(), view.roleCode(), view.enableStatus(),
                view.dataScopeType(), view.customDeptIds(), view.remark(), view.isBuiltin(),
                view.userCount(), view.version(),
                view.permissionItems().stream().map(item -> new RolePermissionItemResponse(
                        item.menuId(), item.parentId(), item.menuName(), item.menuType(),
                        item.permissionCode())).toList());
    }
}
