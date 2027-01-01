package com.riccon.rbac.role.interfaces;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.riccon.rbac.platform.domain.ApiResponse;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.platform.domain.TraceContext;
import com.riccon.rbac.platform.interfaces.RequiresPermission;
import com.riccon.rbac.role.application.AuthorizationMenuNodeView;
import com.riccon.rbac.role.application.AuthorizationQueryService;
import com.riccon.rbac.role.application.CurrentDataScopeView;
import com.riccon.rbac.role.application.CurrentMenusView;
import com.riccon.rbac.role.application.CurrentPermissionsView;
import com.riccon.rbac.role.application.DataScopeCheckView;
import com.riccon.rbac.role.application.PermissionCheckView;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 当前用户授权能力接口入口：API-RBAC-003-09 至 13（仅要求已登录，无固定权限标识）。
 */
@RestController
@RequestMapping("/v1/authz")
public class AuthorizationController {

    private final AuthorizationQueryService authorizationQueryService;

    public AuthorizationController(AuthorizationQueryService authorizationQueryService) {
        this.authorizationQueryService = authorizationQueryService;
    }

    @GetMapping("/permissions")
    @RequiresPermission(RequiresPermission.AUTHENTICATED)
    public ApiResponse<CurrentPermissionsResponse> getCurrentPermissions(
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context, HttpServletRequest request) {
        CurrentPermissionsView view = authorizationQueryService.getCurrentPermissions(context.userId());
        return ApiResponse.success(
                new CurrentPermissionsResponse(view.permissionCodes()), TraceContext.current(request));
    }

    @GetMapping("/data-scope")
    @RequiresPermission(RequiresPermission.AUTHENTICATED)
    public ApiResponse<CurrentDataScopeResponse> getCurrentDataScope(
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context, HttpServletRequest request) {
        CurrentDataScopeView view = authorizationQueryService.getCurrentDataScope(context.userId());
        return ApiResponse.success(
                new CurrentDataScopeResponse(view.all(), view.includeSelf(), view.deptIds()),
                TraceContext.current(request));
    }

    @GetMapping("/data-scope/check")
    @RequiresPermission(RequiresPermission.AUTHENTICATED)
    public ApiResponse<DataScopeCheckResponse> checkDataScope(
            @RequestParam(value = "ownerDeptId", required = false) String ownerDeptId,
            @RequestParam(value = "ownerUserId", required = false) String ownerUserId,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        DataScopeCheckView view = authorizationQueryService.checkDataScope(
                context.userId(), ownerDeptId, ownerUserId);
        return ApiResponse.success(new DataScopeCheckResponse(view.allowed()), TraceContext.current(request));
    }

    @GetMapping("/permission-check")
    @RequiresPermission(RequiresPermission.AUTHENTICATED)
    public ApiResponse<PermissionCheckResponse> checkPermission(
            @RequestParam(value = "permissionCode", required = false) String permissionCode,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        PermissionCheckView view = authorizationQueryService.checkPermission(context.userId(), permissionCode);
        return ApiResponse.success(
                new PermissionCheckResponse(view.permissionCode(), view.allowed()),
                TraceContext.current(request));
    }

    @GetMapping("/menus")
    @RequiresPermission(RequiresPermission.AUTHENTICATED)
    public ApiResponse<CurrentMenusResponse> getCurrentMenus(
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context, HttpServletRequest request) {
        CurrentMenusView view = authorizationQueryService.getCurrentMenus(context.userId());
        return ApiResponse.success(
                new CurrentMenusResponse(toNodeResponses(view.menus())), TraceContext.current(request));
    }

    private List<AuthorizationMenuNodeResponse> toNodeResponses(List<AuthorizationMenuNodeView> nodes) {
        return nodes.stream()
                .map(node -> new AuthorizationMenuNodeResponse(
                        node.menuId(),
                        node.parentId(),
                        node.menuName(),
                        node.menuType(),
                        node.permissionCode(),
                        node.displayOrder(),
                        node.enableStatus(),
                        node.version(),
                        node.createTime(),
                        toNodeResponses(node.children())))
                .toList();
    }
}
