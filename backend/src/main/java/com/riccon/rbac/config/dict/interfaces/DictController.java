package com.riccon.rbac.config.dict.interfaces;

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

import com.riccon.rbac.config.dict.application.DictItemIdVersionView;
import com.riccon.rbac.config.dict.application.DictItemManagementService;
import com.riccon.rbac.config.dict.application.DictItemPageView;
import com.riccon.rbac.config.dict.application.DictItemView;
import com.riccon.rbac.config.dict.application.DictQueryService;
import com.riccon.rbac.config.dict.application.DictTypeIdVersionView;
import com.riccon.rbac.config.dict.application.DictTypeManagementService;
import com.riccon.rbac.config.dict.application.DictTypePageView;
import com.riccon.rbac.config.dict.application.DictTypeView;
import com.riccon.rbac.config.dict.application.EnabledDictItemPageView;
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
 * 字典管理接口入口：API-RBAC-006-01 至 API-RBAC-006-10 字典类型/字典项维护与按编码读取启用项。
 */
@RestController
public class DictController {

    private static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";
    private static final String IDEMPOTENT_REPLAY_HEADER = "Idempotent-Replay";
    private static final String PERMISSION_LIST = "sys:dict:list";
    private static final String PERMISSION_CREATE = "sys:dict:create";
    private static final String PERMISSION_UPDATE = "sys:dict:update";
    private static final String PERMISSION_DELETE = "sys:dict:delete";
    private static final String PERMISSION_READ = "sys:dict:read";

    private final DictQueryService dictQueryService;
    private final DictTypeManagementService dictTypeManagementService;
    private final DictItemManagementService dictItemManagementService;
    private final ClientIpResolver clientIpResolver;

    public DictController(
            DictQueryService dictQueryService,
            DictTypeManagementService dictTypeManagementService,
            DictItemManagementService dictItemManagementService,
            ClientIpResolver clientIpResolver) {
        this.dictQueryService = dictQueryService;
        this.dictTypeManagementService = dictTypeManagementService;
        this.dictItemManagementService = dictItemManagementService;
        this.clientIpResolver = clientIpResolver;
    }

    /** 字典类型列表分页查询（API-RBAC-006-01），权限 sys:dict:list。 */
    @GetMapping("/v1/dict-types")
    @RequiresPermission(PERMISSION_LIST)
    public ApiResponse<DictTypePageResponse> listDictTypes(
            @RequestParam(value = "dictName", required = false) String dictName,
            @RequestParam(value = "dictCode", required = false) String dictCode,
            @RequestParam(value = "enableStatus", required = false) String enableStatus,
            @RequestParam(value = "pageNum", required = false) Integer pageNum,
            @RequestParam(value = "pageSize", required = false) Integer pageSize,
            HttpServletRequest request) {
        DictTypePageView view = dictQueryService.listDictTypes(
                dictName, dictCode, enableStatus, pageNum, pageSize);
        List<DictTypeItemResponse> items = view.list().stream().map(this::toTypeResponse).toList();
        return ApiResponse.success(new DictTypePageResponse(view.total(), items), TraceContext.current(request));
    }

    /** 字典类型详情查询（API-RBAC-006-02），权限 sys:dict:list。 */
    @GetMapping("/v1/dict-types/{dictTypeId}")
    @RequiresPermission(PERMISSION_LIST)
    public ApiResponse<DictTypeItemResponse> getDictTypeDetail(
            @PathVariable("dictTypeId") String dictTypeId, HttpServletRequest request) {
        return ApiResponse.success(
                toTypeResponse(dictQueryService.getDictTypeDetail(dictTypeId)), TraceContext.current(request));
    }

    /** 新增字典类型（API-RBAC-006-03），权限 sys:dict:create 与幂等键。 */
    @PostMapping("/v1/dict-types")
    @RequiresPermission(PERMISSION_CREATE)
    public ResponseEntity<ApiResponse<DictTypeIdVersionResponse>> createDictType(
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            @RequestBody(required = false) CreateDictTypeRequest body,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        if (body == null) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        IdempotencyResult<DictTypeIdVersionView> result = dictTypeManagementService.createDictType(
                context, clientIpResolver.resolve(request), body.dictCode(), body.dictName(),
                body.enableStatus(), body.remark(), idempotencyKey);
        return toTypeIdVersionResponse(result, request);
    }

    /** 编辑字典类型（API-RBAC-006-04），权限 sys:dict:update 与幂等键。 */
    @PutMapping("/v1/dict-types/{dictTypeId}")
    @RequiresPermission(PERMISSION_UPDATE)
    public ResponseEntity<ApiResponse<DictTypeIdVersionResponse>> updateDictType(
            @PathVariable("dictTypeId") String dictTypeId,
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            @RequestBody(required = false) UpdateDictTypeRequest body,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        if (body == null) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        IdempotencyResult<DictTypeIdVersionView> result = dictTypeManagementService.updateDictType(
                context, clientIpResolver.resolve(request), dictTypeId, body.dictCode(), body.dictName(),
                body.enableStatus(), body.remark(), body.version(), idempotencyKey);
        return toTypeIdVersionResponse(result, request);
    }

    /** 删除字典类型（API-RBAC-006-05），权限 sys:dict:delete、幂等键与 version 查询参数。 */
    @DeleteMapping("/v1/dict-types/{dictTypeId}")
    @RequiresPermission(PERMISSION_DELETE)
    public ResponseEntity<ApiResponse<Void>> deleteDictType(
            @PathVariable("dictTypeId") String dictTypeId,
            @RequestParam(value = "version", required = false) String version,
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        IdempotencyResult<Void> result = dictTypeManagementService.deleteDictType(
                context, clientIpResolver.resolve(request), dictTypeId, version, idempotencyKey);
        ResponseEntity.BodyBuilder builder = ResponseEntity.ok();
        if (result.replay()) {
            builder.header(IDEMPOTENT_REPLAY_HEADER, "true");
        }
        return builder.body(ApiResponse.success(null, TraceContext.current(request)));
    }

    /** 字典项列表查询（API-RBAC-006-06），权限 sys:dict:list，支持 itemLabel 包含与 itemValue 精确筛选。 */
    @GetMapping("/v1/dict-types/{dictTypeId}/items")
    @RequiresPermission(PERMISSION_LIST)
    public ApiResponse<DictItemPageResponse> listDictItems(
            @PathVariable("dictTypeId") String dictTypeId,
            @RequestParam(value = "itemLabel", required = false) String itemLabel,
            @RequestParam(value = "itemValue", required = false) String itemValue,
            @RequestParam(value = "pageNum", required = false) Integer pageNum,
            @RequestParam(value = "pageSize", required = false) Integer pageSize,
            HttpServletRequest request) {
        DictItemPageView view = dictQueryService.listDictItems(
                dictTypeId, itemLabel, itemValue, pageNum, pageSize);
        List<DictItemItemResponse> items = view.list().stream().map(this::toItemResponse).toList();
        return ApiResponse.success(new DictItemPageResponse(view.total(), items), TraceContext.current(request));
    }

    /** 新增字典项（API-RBAC-006-07），权限 sys:dict:create 与幂等键。 */
    @PostMapping("/v1/dict-types/{dictTypeId}/items")
    @RequiresPermission(PERMISSION_CREATE)
    public ResponseEntity<ApiResponse<DictItemIdVersionResponse>> createDictItem(
            @PathVariable("dictTypeId") String dictTypeId,
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            @RequestBody(required = false) CreateDictItemRequest body,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        if (body == null) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        IdempotencyResult<DictItemIdVersionView> result = dictItemManagementService.createDictItem(
                context, clientIpResolver.resolve(request), dictTypeId, body.itemValue(), body.itemLabel(),
                body.displayOrder(), body.enableStatus(), idempotencyKey);
        return toItemIdVersionResponse(result, request);
    }

    /** 编辑字典项（API-RBAC-006-08），权限 sys:dict:update 与幂等键。 */
    @PutMapping("/v1/dict-items/{dictItemId}")
    @RequiresPermission(PERMISSION_UPDATE)
    public ResponseEntity<ApiResponse<DictItemIdVersionResponse>> updateDictItem(
            @PathVariable("dictItemId") String dictItemId,
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            @RequestBody(required = false) UpdateDictItemRequest body,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        if (body == null) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        IdempotencyResult<DictItemIdVersionView> result = dictItemManagementService.updateDictItem(
                context, clientIpResolver.resolve(request), dictItemId, body.itemValue(), body.itemLabel(),
                body.displayOrder(), body.enableStatus(), body.version(), idempotencyKey);
        return toItemIdVersionResponse(result, request);
    }

    /** 删除字典项（API-RBAC-006-09），权限 sys:dict:delete、幂等键与 version 查询参数。 */
    @DeleteMapping("/v1/dict-items/{dictItemId}")
    @RequiresPermission(PERMISSION_DELETE)
    public ResponseEntity<ApiResponse<Void>> deleteDictItem(
            @PathVariable("dictItemId") String dictItemId,
            @RequestParam(value = "version", required = false) String version,
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        IdempotencyResult<Void> result = dictItemManagementService.deleteDictItem(
                context, clientIpResolver.resolve(request), dictItemId, version, idempotencyKey);
        ResponseEntity.BodyBuilder builder = ResponseEntity.ok();
        if (result.replay()) {
            builder.header(IDEMPOTENT_REPLAY_HEADER, "true");
        }
        return builder.body(ApiResponse.success(null, TraceContext.current(request)));
    }

    /** 按字典类型编码获取启用字典项（API-RBAC-006-10），权限 sys:dict:read。 */
    @GetMapping("/v1/dictionaries/{dictTypeCode}/items")
    @RequiresPermission(PERMISSION_READ)
    public ApiResponse<EnabledDictItemPageResponse> getEnabledDictItems(
            @PathVariable("dictTypeCode") String dictTypeCode,
            @RequestParam(value = "pageNum", required = false) Integer pageNum,
            @RequestParam(value = "pageSize", required = false) Integer pageSize,
            HttpServletRequest request) {
        EnabledDictItemPageView view = dictQueryService.getEnabledDictItems(dictTypeCode, pageNum, pageSize);
        List<EnabledDictItemResponse> items = view.list().stream()
                .map(item -> new EnabledDictItemResponse(
                        item.itemValue(), item.itemLabel(), item.displayOrder()))
                .toList();
        return ApiResponse.success(
                new EnabledDictItemPageResponse(view.total(), items), TraceContext.current(request));
    }

    private ResponseEntity<ApiResponse<DictTypeIdVersionResponse>> toTypeIdVersionResponse(
            IdempotencyResult<DictTypeIdVersionView> result, HttpServletRequest request) {
        ResponseEntity.BodyBuilder builder = ResponseEntity.ok();
        if (result.replay()) {
            builder.header(IDEMPOTENT_REPLAY_HEADER, "true");
        }
        DictTypeIdVersionView view = result.data();
        return builder.body(ApiResponse.success(
                new DictTypeIdVersionResponse(view.dictTypeId(), view.version()),
                TraceContext.current(request)));
    }

    private ResponseEntity<ApiResponse<DictItemIdVersionResponse>> toItemIdVersionResponse(
            IdempotencyResult<DictItemIdVersionView> result, HttpServletRequest request) {
        ResponseEntity.BodyBuilder builder = ResponseEntity.ok();
        if (result.replay()) {
            builder.header(IDEMPOTENT_REPLAY_HEADER, "true");
        }
        DictItemIdVersionView view = result.data();
        return builder.body(ApiResponse.success(
                new DictItemIdVersionResponse(view.dictItemId(), view.version()),
                TraceContext.current(request)));
    }

    private DictTypeItemResponse toTypeResponse(DictTypeView view) {
        return new DictTypeItemResponse(
                view.dictTypeId(), view.dictCode(), view.dictName(), view.enableStatus(),
                view.remark(), view.version());
    }

    private DictItemItemResponse toItemResponse(DictItemView view) {
        return new DictItemItemResponse(
                view.dictItemId(), view.dictTypeId(), view.itemValue(), view.itemLabel(),
                view.displayOrder(), view.enableStatus(), view.version());
    }
}
