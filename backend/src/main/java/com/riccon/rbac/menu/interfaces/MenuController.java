package com.riccon.rbac.menu.interfaces;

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

import com.riccon.rbac.menu.application.MenuDeleteResultView;
import com.riccon.rbac.menu.application.MenuIdVersionView;
import com.riccon.rbac.menu.application.MenuManagementService;
import com.riccon.rbac.menu.application.MenuStatusView;
import com.riccon.rbac.menu.application.MenuTreeNodeView;
import com.riccon.rbac.menu.application.MenuTreeView;
import com.riccon.rbac.platform.application.ClientIpResolver;
import com.riccon.rbac.platform.application.IdempotencyResult;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.ApiResponse;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.platform.domain.BusinessException;
import com.riccon.rbac.platform.domain.TraceContext;
import com.riccon.rbac.platform.interfaces.RequiresPermission;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 菜单管理接口入口：提供菜单树查询、新增、编辑、启停与删除（API-RBAC-004-01 至 05）。
 */
@RestController
@RequestMapping("/v1/menus")
public class MenuController {

    private static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";
    private static final String IDEMPOTENT_REPLAY_HEADER = "Idempotent-Replay";
    private static final String PERMISSION_LIST = "sys:menu:list";
    private static final String PERMISSION_CREATE = "sys:menu:create";
    private static final String PERMISSION_UPDATE = "sys:menu:update";
    private static final String PERMISSION_STATUS = "sys:menu:status";
    private static final String PERMISSION_DELETE = "sys:menu:delete";

    private final MenuManagementService menuManagementService;
    private final ClientIpResolver clientIpResolver;

    public MenuController(MenuManagementService menuManagementService, ClientIpResolver clientIpResolver) {
        this.menuManagementService = menuManagementService;
        this.clientIpResolver = clientIpResolver;
    }

    /**
     * 查询菜单树（API-RBAC-004-01），需权限 sys:menu:list。
     */
    @GetMapping
    @RequiresPermission(PERMISSION_LIST)
    public ApiResponse<MenuTreeResultResponse> getMenuTree(HttpServletRequest request) {
        MenuTreeView view = menuManagementService.getMenuTree();
        return ApiResponse.success(
                new MenuTreeResultResponse(view.menus().stream().map(this::toResponse).toList()),
                TraceContext.current(request));
    }

    /**
     * 新增菜单节点（API-RBAC-004-02），需权限 sys:menu:create 与 Idempotency-Key 请求头。
     */
    @PostMapping
    @RequiresPermission(PERMISSION_CREATE)
    public ResponseEntity<ApiResponse<MenuIdVersionResponse>> createMenu(
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            @RequestBody CreateMenuRequest createMenuRequest,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        if (createMenuRequest == null) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        IdempotencyResult<MenuIdVersionView> result = menuManagementService.createMenu(
                context,
                clientIpResolver.resolve(request),
                createMenuRequest.parentId(),
                createMenuRequest.menuName(),
                createMenuRequest.menuType(),
                createMenuRequest.permissionCode(),
                createMenuRequest.displayOrder(),
                createMenuRequest.enableStatus(),
                idempotencyKey);
        return toMenuIdVersionResponse(result, request);
    }

    /**
     * 编辑菜单节点（API-RBAC-004-03），需权限 sys:menu:update 与 Idempotency-Key 请求头。
     */
    @PutMapping("/{menuId}")
    @RequiresPermission(PERMISSION_UPDATE)
    public ResponseEntity<ApiResponse<MenuIdVersionResponse>> updateMenu(
            @PathVariable("menuId") String menuId,
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            @RequestBody UpdateMenuRequest updateMenuRequest,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        if (updateMenuRequest == null) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        IdempotencyResult<MenuIdVersionView> result = menuManagementService.updateMenu(
                context,
                clientIpResolver.resolve(request),
                menuId,
                updateMenuRequest.parentId(),
                updateMenuRequest.menuName(),
                updateMenuRequest.menuType(),
                updateMenuRequest.permissionCode(),
                updateMenuRequest.displayOrder(),
                updateMenuRequest.enableStatus(),
                updateMenuRequest.version(),
                idempotencyKey);
        return toMenuIdVersionResponse(result, request);
    }

    /**
     * 启用或停用菜单节点（API-RBAC-004-04），需权限 sys:menu:status 与 Idempotency-Key 请求头。
     */
    @PutMapping("/{menuId}/status")
    @RequiresPermission(PERMISSION_STATUS)
    public ResponseEntity<ApiResponse<MenuStatusResultResponse>> updateMenuStatus(
            @PathVariable("menuId") String menuId,
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            @RequestBody UpdateMenuStatusRequest updateMenuStatusRequest,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        if (updateMenuStatusRequest == null) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        IdempotencyResult<MenuStatusView> result = menuManagementService.updateMenuStatus(
                context,
                clientIpResolver.resolve(request),
                menuId,
                updateMenuStatusRequest.enableStatus(),
                updateMenuStatusRequest.version(),
                idempotencyKey);
        ResponseEntity.BodyBuilder builder = ResponseEntity.ok();
        if (result.replay()) {
            builder.header(IDEMPOTENT_REPLAY_HEADER, "true");
        }
        MenuStatusView view = result.data();
        return builder.body(ApiResponse.success(
                new MenuStatusResultResponse(view.menuId(), view.enableStatus(), view.version()),
                TraceContext.current(request)));
    }

    /**
     * 删除菜单节点（API-RBAC-004-05），需权限 sys:menu:delete、Idempotency-Key 与 version 查询参数。
     */
    @DeleteMapping("/{menuId}")
    @RequiresPermission(PERMISSION_DELETE)
    public ResponseEntity<ApiResponse<DeleteMenuResultResponse>> deleteMenu(
            @PathVariable("menuId") String menuId,
            @RequestParam(value = "version", required = false) String version,
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        IdempotencyResult<MenuDeleteResultView> result = menuManagementService.deleteMenu(
                context,
                clientIpResolver.resolve(request),
                menuId,
                version,
                idempotencyKey);
        ResponseEntity.BodyBuilder builder = ResponseEntity.ok();
        if (result.replay()) {
            builder.header(IDEMPOTENT_REPLAY_HEADER, "true");
        }
        return builder.body(ApiResponse.success(
                new DeleteMenuResultResponse(result.data().affectedRoleCount()),
                TraceContext.current(request)));
    }

    private ResponseEntity<ApiResponse<MenuIdVersionResponse>> toMenuIdVersionResponse(
            IdempotencyResult<MenuIdVersionView> result, HttpServletRequest request) {
        ResponseEntity.BodyBuilder builder = ResponseEntity.ok();
        if (result.replay()) {
            builder.header(IDEMPOTENT_REPLAY_HEADER, "true");
        }
        MenuIdVersionView view = result.data();
        return builder.body(ApiResponse.success(
                new MenuIdVersionResponse(view.menuId(), view.version()),
                TraceContext.current(request)));
    }

    private MenuTreeNodeResponse toResponse(MenuTreeNodeView view) {
        return new MenuTreeNodeResponse(
                view.menuId(),
                view.parentId(),
                view.menuName(),
                view.menuType(),
                view.permissionCode(),
                view.displayOrder(),
                view.enableStatus(),
                view.version(),
                view.createTime(),
                view.children().stream().map(this::toResponse).toList());
    }
}
