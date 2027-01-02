package com.riccon.rbac.config.param.interfaces;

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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.riccon.rbac.config.param.application.ParamIdVersionView;
import com.riccon.rbac.config.param.application.ParamManagementService;
import com.riccon.rbac.config.param.application.ParamPageView;
import com.riccon.rbac.config.param.application.ParamQueryService;
import com.riccon.rbac.config.param.application.ParamStatusResultView;
import com.riccon.rbac.config.param.application.ParamValueView;
import com.riccon.rbac.config.param.application.ParamView;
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
 * 参数管理接口入口：API-RBAC-006-11 至 API-RBAC-006-17 参数维护、启停、删除、按编码读取与详情查询。
 */
@RestController
public class ParamController {

    private static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";
    private static final String IDEMPOTENT_REPLAY_HEADER = "Idempotent-Replay";
    private static final String PERMISSION_LIST = "sys:param:list";
    private static final String PERMISSION_CREATE = "sys:param:create";
    private static final String PERMISSION_UPDATE = "sys:param:update";
    private static final String PERMISSION_STATUS = "sys:param:status";
    private static final String PERMISSION_DELETE = "sys:param:delete";
    private static final String PERMISSION_READ = "sys:param:read";

    private final ParamQueryService paramQueryService;
    private final ParamManagementService paramManagementService;
    private final ClientIpResolver clientIpResolver;

    public ParamController(
            ParamQueryService paramQueryService,
            ParamManagementService paramManagementService,
            ClientIpResolver clientIpResolver) {
        this.paramQueryService = paramQueryService;
        this.paramManagementService = paramManagementService;
        this.clientIpResolver = clientIpResolver;
    }

    /** 参数列表分页查询（API-RBAC-006-11），权限 sys:param:list。 */
    @GetMapping("/v1/params")
    @RequiresPermission(PERMISSION_LIST)
    public ApiResponse<ParamPageResponse> listParams(
            @RequestParam(value = "paramName", required = false) String paramName,
            @RequestParam(value = "paramCode", required = false) String paramCode,
            @RequestParam(value = "enableStatus", required = false) String enableStatus,
            @RequestParam(value = "pageNum", required = false) Integer pageNum,
            @RequestParam(value = "pageSize", required = false) Integer pageSize,
            HttpServletRequest request) {
        ParamPageView view = paramQueryService.listParams(
                paramName, paramCode, enableStatus, pageNum, pageSize);
        List<ParamItemResponse> items = view.list().stream().map(this::toItemResponse).toList();
        return ApiResponse.success(new ParamPageResponse(view.total(), items), TraceContext.current(request));
    }

    /** 参数详情查询（API-RBAC-006-12），权限 sys:param:list。 */
    @GetMapping("/v1/params/{paramId}")
    @RequiresPermission(PERMISSION_LIST)
    public ApiResponse<ParamItemResponse> getParamDetail(
            @PathVariable("paramId") String paramId, HttpServletRequest request) {
        return ApiResponse.success(
                toItemResponse(paramQueryService.getParamDetail(paramId)), TraceContext.current(request));
    }

    /** 新增参数（API-RBAC-006-13），权限 sys:param:create 与幂等键。 */
    @PostMapping("/v1/params")
    @RequiresPermission(PERMISSION_CREATE)
    public ResponseEntity<ApiResponse<ParamIdVersionResponse>> createParam(
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            @RequestBody(required = false) CreateParamRequest body,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        if (body == null) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        IdempotencyResult<ParamIdVersionView> result = paramManagementService.createParam(
                context, clientIpResolver.resolve(request), body.paramCode(), body.paramName(),
                body.paramValue(), body.enableStatus(), body.remark(), idempotencyKey);
        return toIdVersionResponse(result, request);
    }

    /** 编辑参数（API-RBAC-006-14），权限 sys:param:update 与幂等键。 */
    @PutMapping("/v1/params/{paramId}")
    @RequiresPermission(PERMISSION_UPDATE)
    public ResponseEntity<ApiResponse<ParamIdVersionResponse>> updateParam(
            @PathVariable("paramId") String paramId,
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            @RequestBody(required = false) UpdateParamRequest body,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        if (body == null) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        IdempotencyResult<ParamIdVersionView> result = paramManagementService.updateParam(
                context, clientIpResolver.resolve(request), paramId, body.paramCode(), body.paramName(),
                body.paramValue(), body.remark(), body.version(), idempotencyKey);
        return toIdVersionResponse(result, request);
    }

    /** 参数启用或停用（API-RBAC-006-15），权限 sys:param:status 与幂等键。 */
    @PutMapping("/v1/params/{paramId}/status")
    @RequiresPermission(PERMISSION_STATUS)
    public ResponseEntity<ApiResponse<ParamStatusResultResponse>> updateParamStatus(
            @PathVariable("paramId") String paramId,
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            @RequestBody(required = false) UpdateParamStatusRequest body,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        if (body == null) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        IdempotencyResult<ParamStatusResultView> result = paramManagementService.updateParamStatus(
                context, clientIpResolver.resolve(request), paramId, body.enableStatus(),
                body.version(), idempotencyKey);
        ResponseEntity.BodyBuilder builder = ResponseEntity.ok();
        if (result.replay()) {
            builder.header(IDEMPOTENT_REPLAY_HEADER, "true");
        }
        ParamStatusResultView view = result.data();
        return builder.body(ApiResponse.success(
                new ParamStatusResultResponse(view.paramId(), view.enableStatus(), view.version()),
                TraceContext.current(request)));
    }

    /** 删除参数（API-RBAC-006-16），权限 sys:param:delete、幂等键与 version 查询参数。 */
    @DeleteMapping("/v1/params/{paramId}")
    @RequiresPermission(PERMISSION_DELETE)
    public ResponseEntity<ApiResponse<Void>> deleteParam(
            @PathVariable("paramId") String paramId,
            @RequestParam(value = "version", required = false) String version,
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        IdempotencyResult<Void> result = paramManagementService.deleteParam(
                context, clientIpResolver.resolve(request), paramId, version, idempotencyKey);
        ResponseEntity.BodyBuilder builder = ResponseEntity.ok();
        if (result.replay()) {
            builder.header(IDEMPOTENT_REPLAY_HEADER, "true");
        }
        return builder.body(ApiResponse.success(null, TraceContext.current(request)));
    }

    /** 按参数编码读取参数值（API-RBAC-006-17），权限 sys:param:read。 */
    @GetMapping("/v1/params/by-code/{paramCode}")
    @RequiresPermission(PERMISSION_READ)
    public ApiResponse<ParamValueResultResponse> getParamByCode(
            @PathVariable("paramCode") String paramCode, HttpServletRequest request) {
        ParamValueView view = paramQueryService.getParamByCode(paramCode);
        return ApiResponse.success(
                new ParamValueResultResponse(view.paramCode(), view.paramName(), view.paramValue()),
                TraceContext.current(request));
    }

    private ResponseEntity<ApiResponse<ParamIdVersionResponse>> toIdVersionResponse(
            IdempotencyResult<ParamIdVersionView> result, HttpServletRequest request) {
        ResponseEntity.BodyBuilder builder = ResponseEntity.ok();
        if (result.replay()) {
            builder.header(IDEMPOTENT_REPLAY_HEADER, "true");
        }
        ParamIdVersionView view = result.data();
        return builder.body(ApiResponse.success(
                new ParamIdVersionResponse(view.paramId(), view.version()),
                TraceContext.current(request)));
    }

    private ParamItemResponse toItemResponse(ParamView view) {
        return new ParamItemResponse(
                view.paramId(), view.paramCode(), view.paramName(), view.paramValue(),
                view.enableStatus(), view.remark(), view.version());
    }
}
