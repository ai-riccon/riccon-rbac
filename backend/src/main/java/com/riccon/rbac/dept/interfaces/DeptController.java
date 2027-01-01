package com.riccon.rbac.dept.interfaces;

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

import com.riccon.rbac.dept.application.DeptIdVersionView;
import com.riccon.rbac.dept.application.DeptManagementService;
import com.riccon.rbac.dept.application.DeptTreeNodeView;
import com.riccon.rbac.dept.application.DeptTreeView;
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
 * 部门管理接口入口：提供部门树查询、新增、编辑与删除（API-RBAC-005-01 至 04）。
 */
@RestController
@RequestMapping("/v1/depts")
public class DeptController {

    private static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";
    private static final String IDEMPOTENT_REPLAY_HEADER = "Idempotent-Replay";
    private static final String PERMISSION_LIST = "sys:dept:list";
    private static final String PERMISSION_CREATE = "sys:dept:create";
    private static final String PERMISSION_UPDATE = "sys:dept:update";
    private static final String PERMISSION_DELETE = "sys:dept:delete";

    private final DeptManagementService deptManagementService;
    private final ClientIpResolver clientIpResolver;

    public DeptController(DeptManagementService deptManagementService, ClientIpResolver clientIpResolver) {
        this.deptManagementService = deptManagementService;
        this.clientIpResolver = clientIpResolver;
    }

    /**
     * 查询部门树（API-RBAC-005-01），需权限 sys:dept:list。
     */
    @GetMapping
    @RequiresPermission(PERMISSION_LIST)
    public ApiResponse<DeptTreeResultResponse> getDeptTree(HttpServletRequest request) {
        DeptTreeView view = deptManagementService.getDeptTree();
        List<DeptTreeNodeResponse> depts = view.depts().stream().map(this::toResponse).toList();
        return ApiResponse.success(new DeptTreeResultResponse(depts), TraceContext.current(request));
    }

    /**
     * 新增部门（API-RBAC-005-02），需权限 sys:dept:create 与 Idempotency-Key 请求头。
     */
    @PostMapping
    @RequiresPermission(PERMISSION_CREATE)
    public ResponseEntity<ApiResponse<DeptIdVersionResponse>> createDept(
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            @RequestBody CreateDeptRequest createDeptRequest,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        if (createDeptRequest == null) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        IdempotencyResult<DeptIdVersionView> result = deptManagementService.createDept(
                context,
                clientIpResolver.resolve(request),
                createDeptRequest.parentId(),
                createDeptRequest.deptName(),
                createDeptRequest.displayOrder(),
                createDeptRequest.remark(),
                idempotencyKey);
        return toDeptIdVersionResponse(result, request);
    }

    /**
     * 编辑部门（API-RBAC-005-03），需权限 sys:dept:update 与 Idempotency-Key 请求头。
     */
    @PutMapping("/{deptId}")
    @RequiresPermission(PERMISSION_UPDATE)
    public ResponseEntity<ApiResponse<DeptIdVersionResponse>> updateDept(
            @PathVariable("deptId") String deptId,
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            @RequestBody UpdateDeptRequest updateDeptRequest,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        if (updateDeptRequest == null) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        IdempotencyResult<DeptIdVersionView> result = deptManagementService.updateDept(
                context,
                clientIpResolver.resolve(request),
                deptId,
                updateDeptRequest.parentId(),
                updateDeptRequest.deptName(),
                updateDeptRequest.displayOrder(),
                updateDeptRequest.remark(),
                updateDeptRequest.version(),
                idempotencyKey);
        return toDeptIdVersionResponse(result, request);
    }

    /**
     * 删除部门（API-RBAC-005-04），需权限 sys:dept:delete、Idempotency-Key 与 version 查询参数。
     */
    @DeleteMapping("/{deptId}")
    @RequiresPermission(PERMISSION_DELETE)
    public ResponseEntity<ApiResponse<Void>> deleteDept(
            @PathVariable("deptId") String deptId,
            @RequestParam(value = "version", required = false) String version,
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        IdempotencyResult<Void> result = deptManagementService.deleteDept(
                context,
                clientIpResolver.resolve(request),
                deptId,
                version,
                idempotencyKey);
        ResponseEntity.BodyBuilder builder = ResponseEntity.ok();
        if (result.replay()) {
            builder.header(IDEMPOTENT_REPLAY_HEADER, "true");
        }
        return builder.body(ApiResponse.success(null, TraceContext.current(request)));
    }

    private ResponseEntity<ApiResponse<DeptIdVersionResponse>> toDeptIdVersionResponse(
            IdempotencyResult<DeptIdVersionView> result, HttpServletRequest request) {
        ResponseEntity.BodyBuilder builder = ResponseEntity.ok();
        if (result.replay()) {
            builder.header(IDEMPOTENT_REPLAY_HEADER, "true");
        }
        DeptIdVersionView view = result.data();
        return builder.body(ApiResponse.success(
                new DeptIdVersionResponse(view.deptId(), view.version()),
                TraceContext.current(request)));
    }

    private DeptTreeNodeResponse toResponse(DeptTreeNodeView view) {
        List<DeptTreeNodeResponse> children = view.children().stream().map(this::toResponse).toList();
        return new DeptTreeNodeResponse(
                view.deptId(),
                view.parentId(),
                view.deptName(),
                view.displayOrder(),
                view.remark(),
                view.isRoot(),
                view.version(),
                view.createTime(),
                children);
    }
}
