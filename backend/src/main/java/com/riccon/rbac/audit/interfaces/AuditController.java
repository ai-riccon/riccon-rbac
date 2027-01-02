package com.riccon.rbac.audit.interfaces;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.riccon.rbac.audit.application.export.AuditExportService;
import com.riccon.rbac.audit.application.export.LoginLogExportCriteria;
import com.riccon.rbac.audit.application.export.OperationLogExportCriteria;
import com.riccon.rbac.audit.application.query.AuditFullAccountService;
import com.riccon.rbac.audit.application.query.FullAccountView;
import com.riccon.rbac.audit.application.query.LoginLogPageView;
import com.riccon.rbac.audit.application.query.LoginLogQueryService;
import com.riccon.rbac.audit.application.query.OperationLogPageView;
import com.riccon.rbac.audit.application.query.OperationLogQueryService;
import com.riccon.rbac.audit.domain.AuditError;
import com.riccon.rbac.audit.domain.AuditOperationException;
import com.riccon.rbac.platform.application.ClientIpResolver;
import com.riccon.rbac.platform.domain.ApiResponse;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.platform.domain.TraceContext;
import com.riccon.rbac.platform.interfaces.RequiresPermission;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 审计查询接口入口：API-RBAC-007-01 操作审计查询、API-RBAC-007-02 登录日志查询与
 * API-RBAC-007-05 完整账号查看；查询接口服务端校验 sys:audit:query，完整账号由应用服务校验并留痕。
 */
@RestController
@RequestMapping("/v1/audit")
public class AuditController {

    private static final String PERMISSION_AUDIT_QUERY = "sys:audit:query";

    private final OperationLogQueryService operationLogQueryService;
    private final LoginLogQueryService loginLogQueryService;
    private final AuditFullAccountService fullAccountService;
    private final AuditExportService auditExportService;
    private final ClientIpResolver clientIpResolver;

    public AuditController(
            OperationLogQueryService operationLogQueryService,
            LoginLogQueryService loginLogQueryService,
            AuditFullAccountService fullAccountService,
            AuditExportService auditExportService,
            ClientIpResolver clientIpResolver) {
        this.operationLogQueryService = operationLogQueryService;
        this.loginLogQueryService = loginLogQueryService;
        this.fullAccountService = fullAccountService;
        this.auditExportService = auditExportService;
        this.clientIpResolver = clientIpResolver;
    }

    /** 操作审计查询（API-RBAC-007-01），支持条件筛选、浅翻页与复合游标分页。 */
    @GetMapping("/operation-logs")
    @RequiresPermission(PERMISSION_AUDIT_QUERY)
    public ApiResponse<OperationLogPageResponse> listOperationLogs(
            @RequestParam(value = "startTime", required = false) String startTime,
            @RequestParam(value = "endTime", required = false) String endTime,
            @RequestParam(value = "operatorAccount", required = false) String operatorAccount,
            @RequestParam(value = "moduleType", required = false) String moduleType,
            @RequestParam(value = "operationType", required = false) String operationType,
            @RequestParam(value = "resultStatus", required = false) String resultStatus,
            @RequestParam(value = "pageNum", required = false) String pageNum,
            @RequestParam(value = "pageSize", required = false) String pageSize,
            @RequestParam(value = "cursor", required = false) String cursor,
            HttpServletRequest request) {
        OperationLogPageView view = operationLogQueryService.listOperationLogs(
                startTime, endTime, operatorAccount, moduleType, operationType, resultStatus,
                pageNum, pageSize, cursor);
        List<OperationLogItemResponse> items = view.list().stream()
                .map(item -> new OperationLogItemResponse(
                        item.logId(), item.operateTime(), item.operatorId(), item.operatorAccount(),
                        item.sourceIp(), item.moduleType(), item.operationType(), item.targetType(),
                        item.targetId(), item.targetName(), item.resultStatus(), item.changeBefore(),
                        item.changeAfter(), item.extraInfo(), item.failureReason()))
                .toList();
        return ApiResponse.success(
                new OperationLogPageResponse(view.total(), view.totalCapped(), items, view.nextCursor()),
                TraceContext.current(request));
    }

    /** 登录日志查询（API-RBAC-007-02），支持条件筛选、浅翻页与复合游标分页。 */
    @GetMapping("/login-logs")
    @RequiresPermission(PERMISSION_AUDIT_QUERY)
    public ApiResponse<LoginLogPageResponse> listLoginLogs(
            @RequestParam(value = "startTime", required = false) String startTime,
            @RequestParam(value = "endTime", required = false) String endTime,
            @RequestParam(value = "loginAccount", required = false) String loginAccount,
            @RequestParam(value = "sourceIp", required = false) String sourceIp,
            @RequestParam(value = "resultStatus", required = false) String resultStatus,
            @RequestParam(value = "eventType", required = false) String eventType,
            @RequestParam(value = "pageNum", required = false) String pageNum,
            @RequestParam(value = "pageSize", required = false) String pageSize,
            @RequestParam(value = "cursor", required = false) String cursor,
            HttpServletRequest request) {
        LoginLogPageView view = loginLogQueryService.listLoginLogs(
                startTime, endTime, loginAccount, sourceIp, resultStatus, eventType,
                pageNum, pageSize, cursor);
        List<LoginLogItemResponse> items = view.list().stream()
                .map(item -> new LoginLogItemResponse(
                        item.logId(), item.operateTime(), item.loginAccount(), item.eventType(),
                        item.sourceIp(), item.resultStatus(), item.failureReason(),
                        item.operatorId(), item.operatorAccount()))
                .toList();
        return ApiResponse.success(
                new LoginLogPageResponse(view.total(), view.totalCapped(), items, view.nextCursor()),
                TraceContext.current(request));
    }

    /** 操作审计同步流式 CSV 导出（API-RBAC-007-03），权限与预检由应用服务校验并留痕。 */
    @PostMapping("/operation-logs/export")
    @RequiresPermission(RequiresPermission.AUTHENTICATED)
    public void exportOperationLogs(
            @RequestBody(required = false) OperationLogExportRequest body,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request,
            HttpServletResponse response) {
        OperationLogExportCriteria criteria = body == null
                ? null
                : new OperationLogExportCriteria(
                        body.startTime(), body.endTime(), body.operatorAccount(),
                        body.moduleType(), body.operationType(), body.resultStatus());
        auditExportService.exportOperationLogs(
                context, clientIpResolver.resolve(request), criteria, response);
    }

    /** 登录日志同步流式 CSV 导出（API-RBAC-007-04），权限与预检由应用服务校验并留痕。 */
    @PostMapping("/login-logs/export")
    @RequiresPermission(RequiresPermission.AUTHENTICATED)
    public void exportLoginLogs(
            @RequestBody(required = false) LoginLogExportRequest body,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request,
            HttpServletResponse response) {
        LoginLogExportCriteria criteria = body == null
                ? null
                : new LoginLogExportCriteria(
                        body.startTime(), body.endTime(), body.loginAccount(),
                        body.sourceIp(), body.resultStatus(), body.eventType());
        auditExportService.exportLoginLogs(
                context, clientIpResolver.resolve(request), criteria, response);
    }

    /** 查看完整操作人或登录账号（API-RBAC-007-05），豁免幂等键且不缓存敏感响应。 */
    @PostMapping("/full-accounts")
    @RequiresPermission(RequiresPermission.AUTHENTICATED)
    public ApiResponse<FullAccountResultResponse> viewFullAuditAccounts(
            @RequestBody(required = false) FullAccountRequest body,
            @RequestAttribute(AuthContext.REQUEST_ATTRIBUTE) AuthContext context,
            HttpServletRequest request) {
        FullAccountResultResponse response = body == null
                ? failInvalid()
                : toFullAccountResponse(fullAccountService.viewFullAccounts(
                        context, clientIpResolver.resolve(request),
                        body.logType(), body.logId(), body.operateTime()));
        return ApiResponse.success(response, TraceContext.current(request));
    }

    private FullAccountResultResponse failInvalid() {
        throw new AuditOperationException(AuditError.INVALID_PARAM);
    }

    private FullAccountResultResponse toFullAccountResponse(FullAccountView view) {
        return new FullAccountResultResponse(
                view.logType(), view.logId(), view.operateTime(), view.operatorAccount(), view.loginAccount());
    }
}
