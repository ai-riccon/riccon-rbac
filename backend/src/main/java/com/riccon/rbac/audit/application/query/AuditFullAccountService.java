package com.riccon.rbac.audit.application.query;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.riccon.rbac.audit.domain.AuditError;
import com.riccon.rbac.audit.domain.AuditLoginLog;
import com.riccon.rbac.audit.domain.AuditLoginLogRepository;
import com.riccon.rbac.audit.domain.AuditOperationException;
import com.riccon.rbac.audit.domain.AuditOperationLog;
import com.riccon.rbac.audit.domain.AuditOperationLogRepository;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.platform.domain.BusinessException;
import com.riccon.rbac.role.api.PermissionCheckService;

/**
 * 查看完整审计账号应用服务（API-RBAC-007-05）：校验敏感数据查看权限，按日志类型与分区键定位记录，
 * 成功路径先独立事务写审计后返回完整账号，无权限/资源不存在写失败审计并保持原 4xx 响应。
 */
@Service
public class AuditFullAccountService {

    private static final String PERMISSION_SENSITIVE = "sys:sensitive-data:view";
    private static final String LOG_TYPE_OPERATION = "OPERATION_LOG";
    private static final String LOG_TYPE_LOGIN = "LOGIN_LOG";

    private final PermissionCheckService permissionCheckService;
    private final AuditOperationLogRepository operationLogRepository;
    private final AuditLoginLogRepository loginLogRepository;
    private final AuditAccountAuditLogger auditLogger;
    private final AuditLogViewAssembler assembler;

    public AuditFullAccountService(
            PermissionCheckService permissionCheckService,
            AuditOperationLogRepository operationLogRepository,
            AuditLoginLogRepository loginLogRepository,
            AuditAccountAuditLogger auditLogger,
            AuditLogViewAssembler assembler) {
        this.permissionCheckService = permissionCheckService;
        this.operationLogRepository = operationLogRepository;
        this.loginLogRepository = loginLogRepository;
        this.auditLogger = auditLogger;
        this.assembler = assembler;
    }

    /**
     * 查看完整操作人账号或登录账号；注意不包整体事务，以便独立审计成功后才返回敏感数据。
     *
     * @param operator 当前认证上下文
     * @param sourceIp 来源地址
     * @param logTypeText 日志类型 OPERATION_LOG/LOGIN_LOG
     * @param logIdText 日志标识十进制字符串
     * @param operateTimeText 操作时间 ISO 8601（带偏移）
     * @return 完整账号视图
     */
    public FullAccountView viewFullAccounts(
            AuthContext operator,
            String sourceIp,
            String logTypeText,
            String logIdText,
            String operateTimeText) {
        String logType = normalizeLogType(logTypeText);
        long logId = AuditQueryParser.parseLogId(logIdText);
        LocalDateTime operateTime = AuditQueryParser.parseOperateTime(operateTimeText);
        String logIdValue = String.valueOf(logId);
        if (!permissionCheckService.hasPermission(operator.userId(), PERMISSION_SENSITIVE)) {
            auditLogger.recordFailure(operator, sourceIp, logType, logIdValue, "无权限");
            throw new BusinessException(ApiErrorCode.COMMON_FORBIDDEN);
        }
        if (LOG_TYPE_OPERATION.equals(logType)) {
            return viewOperationLog(operator, sourceIp, logId, logIdValue, operateTime);
        }
        return viewLoginLog(operator, sourceIp, logId, logIdValue, operateTime);
    }

    private FullAccountView viewOperationLog(
            AuthContext operator, String sourceIp, long logId, String logIdValue, LocalDateTime operateTime) {
        Optional<AuditOperationLog> optional = operationLogRepository.findByIdAndOperateTime(logId, operateTime);
        if (optional.isEmpty()) {
            auditLogger.recordFailure(operator, sourceIp, LOG_TYPE_OPERATION, logIdValue, "资源不存在");
            throw new BusinessException(ApiErrorCode.COMMON_NOT_FOUND);
        }
        AuditOperationLog log = optional.get();
        auditLogger.recordSuccess(operator, sourceIp, LOG_TYPE_OPERATION, logIdValue);
        return new FullAccountView(
                LOG_TYPE_OPERATION,
                logIdValue,
                assembler.formatTime(log.operateTime()),
                log.operatorAccount(),
                null);
    }

    private FullAccountView viewLoginLog(
            AuthContext operator, String sourceIp, long logId, String logIdValue, LocalDateTime operateTime) {
        Optional<AuditLoginLog> optional = loginLogRepository.findByIdAndOperateTime(logId, operateTime);
        if (optional.isEmpty()) {
            auditLogger.recordFailure(operator, sourceIp, LOG_TYPE_LOGIN, logIdValue, "资源不存在");
            throw new BusinessException(ApiErrorCode.COMMON_NOT_FOUND);
        }
        AuditLoginLog log = optional.get();
        auditLogger.recordSuccess(operator, sourceIp, LOG_TYPE_LOGIN, logIdValue);
        String operatorAccount = log.operatorAccount().isEmpty() ? null : log.operatorAccount();
        return new FullAccountView(
                LOG_TYPE_LOGIN,
                logIdValue,
                assembler.formatTime(log.operateTime()),
                operatorAccount,
                log.loginAccount());
    }

    private String normalizeLogType(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new AuditOperationException(AuditError.INVALID_PARAM);
        }
        String trimmed = raw.trim();
        if (!LOG_TYPE_OPERATION.equals(trimmed) && !LOG_TYPE_LOGIN.equals(trimmed)) {
            throw new AuditOperationException(AuditError.INVALID_PARAM);
        }
        return trimmed;
    }
}
