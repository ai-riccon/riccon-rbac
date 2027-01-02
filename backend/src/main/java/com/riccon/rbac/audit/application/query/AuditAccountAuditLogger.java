package com.riccon.rbac.audit.application.query;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import com.riccon.rbac.audit.api.AuditConstants;
import com.riccon.rbac.audit.api.AuditWriter;
import com.riccon.rbac.audit.api.OperationLogCommand;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * 完整账号查看审计记录器：成功路径先以独立 REQUIRES_NEW 事务留痕，首次加最多 3 次重试均失败
 * 按失败关闭返回 100008；拒绝类失败审计重试失败仅记录 ERROR 与 P1-ALERT，不改变原 4xx 响应。
 */
@Component
public class AuditAccountAuditLogger {

    private static final Logger LOGGER = LoggerFactory.getLogger(AuditAccountAuditLogger.class);
    private static final int MAX_ATTEMPTS = 4;
    private static final int MODULE_AUDIT = 7;

    private final AuditWriter auditWriter;
    private final Clock clock;
    private final TransactionTemplate independentTransactionTemplate;

    public AuditAccountAuditLogger(
            AuditWriter auditWriter, Clock clock, PlatformTransactionManager transactionManager) {
        this.auditWriter = auditWriter;
        this.clock = clock;
        this.independentTransactionTemplate = new TransactionTemplate(transactionManager);
        // 敏感读取审计独立于其他事务，失败关闭或按原拒绝响应返回，因此显式使用 REQUIRES_NEW。
        this.independentTransactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /** 写入查看完整账号成功审计；4 次尝试（首次+3 次重试）均失败抛出 100008。 */
    public void recordSuccess(AuthContext operator, String sourceIp, String logType, String logId) {
        OperationLogCommand command = command(
                operator, sourceIp, logType, logId, AuditConstants.RESULT_SUCCESS, "");
        execute(command, logType, logId, true);
    }

    /** 写入查看完整账号失败审计；4 次尝试均失败仅记录 ERROR 与 P1-ALERT，不抛出。 */
    public void recordFailure(
            AuthContext operator, String sourceIp, String logType, String logId, String failureReason) {
        OperationLogCommand command = command(
                operator, sourceIp, logType, logId, AuditConstants.RESULT_FAILURE,
                failureReason == null ? "" : failureReason);
        execute(command, logType, logId, false);
    }

    private OperationLogCommand command(
            AuthContext operator,
            String sourceIp,
            String logType,
            String logId,
            int resultStatus,
            String failureReason) {
        return new OperationLogCommand(
                LocalDateTime.now(clock).truncatedTo(ChronoUnit.MILLIS),
                operator.userId(),
                operator.loginAccount(),
                sourceIp,
                MODULE_AUDIT,
                AuditConstants.OPERATION_VIEW_FULL_INFO,
                AuditConstants.TARGET_AUDIT_LOG,
                logId,
                logType,
                resultStatus,
                "",
                "",
                "",
                failureReason);
    }

    private void execute(OperationLogCommand command, String logType, String logId, boolean failClosed) {
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                independentTransactionTemplate.executeWithoutResult(status -> auditWriter.writeOperationLog(command));
                return;
            } catch (RuntimeException exception) {
                if (attempt == MAX_ATTEMPTS) {
                    LOGGER.error(
                            "[P1-ALERT] 查看完整审计账号审计写入 {} 次尝试仍失败 logType={} logId={}",
                            MAX_ATTEMPTS, logType, logId, exception);
                } else {
                    LOGGER.warn("查看完整审计账号审计写入失败，准备重试 attempt={} logType={}", attempt, logType);
                }
            }
        }
        if (failClosed) {
            throw new BusinessException(ApiErrorCode.COMMON_AUDIT_WRITE_FAILED);
        }
    }
}
