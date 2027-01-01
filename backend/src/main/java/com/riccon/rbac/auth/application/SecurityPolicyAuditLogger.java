package com.riccon.rbac.auth.application;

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
import com.riccon.rbac.auth.domain.SecurityPolicy;
import com.riccon.rbac.platform.domain.AuthContext;

import tools.jackson.databind.ObjectMapper;

/**
 * 安全策略操作审计记录器：成功审计加入业务事务记录变更前后值；失败审计独立事务最多重试 3 次，
 * 仅记录失败原因且不记录变更前后值，写审计统一经 IF-AUDIT-07 公开接口。
 */
@Component
public class SecurityPolicyAuditLogger {

    private static final Logger LOGGER = LoggerFactory.getLogger(SecurityPolicyAuditLogger.class);
    private static final int FAILURE_AUDIT_MAX_ATTEMPTS = 3;
    private static final String TARGET_NAME = "安全策略";

    private final AuditWriter auditWriter;
    private final Clock clock;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate failureTransactionTemplate;

    public SecurityPolicyAuditLogger(
            AuditWriter auditWriter,
            Clock clock,
            ObjectMapper objectMapper,
            PlatformTransactionManager transactionManager) {
        this.auditWriter = auditWriter;
        this.clock = clock;
        this.objectMapper = objectMapper;
        this.failureTransactionTemplate = new TransactionTemplate(transactionManager);
        // 失败写操作审计必须在业务事务回滚后保留，因此显式使用 REQUIRES_NEW。
        this.failureTransactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /**
     * 写入安全策略修改成功审计，加入调用方当前业务事务并记录变更前后值快照。
     */
    public void recordSuccess(
            AuthContext operator,
            String sourceIp,
            int operationType,
            SecurityPolicy before,
            int beforeVersion,
            SecurityPolicy after,
            int afterVersion) {
        auditWriter.writeOperationLog(new OperationLogCommand(
                now(),
                operator.userId(),
                operator.loginAccount(),
                sourceIp,
                AuditConstants.MODULE_AUTH,
                operationType,
                AuditConstants.TARGET_SECURITY_POLICY,
                "",
                TARGET_NAME,
                AuditConstants.RESULT_SUCCESS,
                serializeSnapshot(before.toSnapshot(beforeVersion)),
                serializeSnapshot(after.toSnapshot(afterVersion)),
                "",
                ""));
    }

    /**
     * 写入安全策略修改失败审计：使用独立 REQUIRES_NEW 事务重试 3 次，失败记录 ERROR 与 P1-ALERT 日志且不抛出。
     */
    public void recordFailure(AuthContext operator, String sourceIp, int operationType, String failureReason) {
        OperationLogCommand command = new OperationLogCommand(
                now(),
                operator.userId(),
                operator.loginAccount(),
                sourceIp,
                AuditConstants.MODULE_AUTH,
                operationType,
                AuditConstants.TARGET_SECURITY_POLICY,
                "",
                TARGET_NAME,
                AuditConstants.RESULT_FAILURE,
                "",
                "",
                "",
                failureReason == null ? "" : failureReason);
        for (int attempt = 1; attempt <= FAILURE_AUDIT_MAX_ATTEMPTS; attempt++) {
            try {
                failureTransactionTemplate.executeWithoutResult(status -> auditWriter.writeOperationLog(command));
                return;
            } catch (RuntimeException exception) {
                if (attempt == FAILURE_AUDIT_MAX_ATTEMPTS) {
                    LOGGER.error(
                            "P1-ALERT 安全策略失败操作审计写入重试 {} 次仍失败 operationType={}",
                            FAILURE_AUDIT_MAX_ATTEMPTS,
                            operationType,
                            exception);
                } else {
                    LOGGER.warn("安全策略失败操作审计写入失败，准备重试 attempt={} operationType={}",
                            attempt, operationType);
                }
            }
        }
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.MILLIS);
    }

    private String serializeSnapshot(java.util.Map<String, Object> snapshot) {
        return objectMapper.writeValueAsString(snapshot);
    }
}
