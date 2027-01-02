package com.riccon.rbac.audit.application.export;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.riccon.rbac.audit.domain.AuditError;
import com.riccon.rbac.audit.domain.AuditOperationException;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.platform.domain.BusinessException;
import com.riccon.rbac.role.api.PermissionCheckService;

import jakarta.servlet.http.HttpServletResponse;

/**
 * 审计导出应用服务：编排导出权限校验、时间与参数预检、并发租约、开始即留痕成功审计与流式导出，
 * 预检拒绝与流中止追加失败导出审计；成功后保留连接释放与响应语义。
 */
@Service
public class AuditExportService {

    private static final Logger LOGGER = LoggerFactory.getLogger(AuditExportService.class);
    private static final String PERMISSION_AUDIT_EXPORT = "sys:audit:export";

    private final PermissionCheckService permissionCheckService;
    private final AuditExportConcurrencyLimiter concurrencyLimiter;
    private final AuditExportAuditLogger auditLogger;
    private final AuditExportStreamer streamer;

    public AuditExportService(
            PermissionCheckService permissionCheckService,
            AuditExportConcurrencyLimiter concurrencyLimiter,
            AuditExportAuditLogger auditLogger,
            AuditExportStreamer streamer) {
        this.permissionCheckService = permissionCheckService;
        this.concurrencyLimiter = concurrencyLimiter;
        this.auditLogger = auditLogger;
        this.streamer = streamer;
    }

    /** 导出操作审计 CSV（API-RBAC-007-03），无导出权限写失败审计并返回 100003。 */
    public void exportOperationLogs(
            AuthContext operator,
            String sourceIp,
            OperationLogExportCriteria criteria,
            HttpServletResponse response) {
        AuditExportType type = AuditExportType.OPERATION_LOG;
        requireExportPermission(operator, sourceIp, type);
        OperationLogExportQuery query;
        try {
            query = AuditExportParser.parseOperationQuery(criteria);
        } catch (AuditOperationException exception) {
            auditLogger.recordFailure(
                    operator, sourceIp, type, auditLogger.baseConditions(type), exception.getMessage());
            throw exception;
        }
        String conditions = auditLogger.operationConditions(type, query);
        try (AuditExportConcurrencyLimiter.Lease lease = acquireLease(operator, sourceIp, type, conditions)) {
            auditLogger.recordStartSuccess(operator, sourceIp, type, conditions);
            try {
                streamer.streamOperationLogs(query, response);
            } catch (AuditExportAbortedException exception) {
                LOGGER.warn("审计操作审计导出流中止 userId={} reason={}", operator.userId(), exception.getMessage());
                auditLogger.recordFailure(operator, sourceIp, type, conditions, exception.getMessage());
            } catch (RuntimeException exception) {
                LOGGER.warn("审计操作审计导出流异常 userId={}", operator.userId(), exception);
                auditLogger.recordFailure(operator, sourceIp, type, conditions, "流异常");
            }
        }
    }

    /** 导出登录日志 CSV（API-RBAC-007-04），无导出权限写失败审计并返回 100003。 */
    public void exportLoginLogs(
            AuthContext operator,
            String sourceIp,
            LoginLogExportCriteria criteria,
            HttpServletResponse response) {
        AuditExportType type = AuditExportType.LOGIN_LOG;
        requireExportPermission(operator, sourceIp, type);
        LoginLogExportQuery query;
        try {
            query = AuditExportParser.parseLoginQuery(criteria);
        } catch (AuditOperationException exception) {
            auditLogger.recordFailure(
                    operator, sourceIp, type, auditLogger.baseConditions(type), exception.getMessage());
            throw exception;
        }
        String conditions = auditLogger.loginConditions(type, query);
        try (AuditExportConcurrencyLimiter.Lease lease = acquireLease(operator, sourceIp, type, conditions)) {
            auditLogger.recordStartSuccess(operator, sourceIp, type, conditions);
            try {
                streamer.streamLoginLogs(query, response);
            } catch (AuditExportAbortedException exception) {
                LOGGER.warn("审计登录日志导出流中止 userId={} reason={}", operator.userId(), exception.getMessage());
                auditLogger.recordFailure(operator, sourceIp, type, conditions, exception.getMessage());
            } catch (RuntimeException exception) {
                LOGGER.warn("审计登录日志导出流异常 userId={}", operator.userId(), exception);
                auditLogger.recordFailure(operator, sourceIp, type, conditions, "流异常");
            }
        }
    }

    private void requireExportPermission(AuthContext operator, String sourceIp, AuditExportType type) {
        boolean allowed;
        try {
            allowed = permissionCheckService.hasPermission(operator.userId(), PERMISSION_AUDIT_EXPORT);
        } catch (RuntimeException exception) {
            LOGGER.error("审计导出权限校验异常，按默认拒绝处理 userId={}", operator.userId(), exception);
            allowed = false;
        }
        if (!allowed) {
            auditLogger.recordFailure(
                    operator, sourceIp, type, auditLogger.baseConditions(type), "无权限");
            throw new BusinessException(ApiErrorCode.COMMON_FORBIDDEN);
        }
    }

    private AuditExportConcurrencyLimiter.Lease acquireLease(
            AuthContext operator, String sourceIp, AuditExportType type, String conditions) {
        Optional<AuditExportConcurrencyLimiter.Lease> lease = concurrencyLimiter.tryAcquire(operator.userId());
        if (lease.isEmpty()) {
            auditLogger.recordFailure(operator, sourceIp, type, conditions, "导出并发超限");
            throw new AuditOperationException(AuditError.EXPORT_CONCURRENCY_EXCEEDED);
        }
        return lease.get();
    }
}
