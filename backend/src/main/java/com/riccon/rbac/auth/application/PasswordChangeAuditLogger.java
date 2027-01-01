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
import com.riccon.rbac.platform.domain.AuthContext;

/**
 * 修改本人密码操作审计记录器：成功审计加入业务事务且不记录任何密码值或密码字段，
 * 失败审计在业务事务回滚后以独立事务最多重试 3 次，仅记录失败原因。
 */
@Component
public class PasswordChangeAuditLogger {

    private static final Logger LOGGER = LoggerFactory.getLogger(PasswordChangeAuditLogger.class);
    private static final int FAILURE_AUDIT_MAX_ATTEMPTS = 3;

    private final AuditWriter auditWriter;
    private final Clock clock;
    private final TransactionTemplate failureTransactionTemplate;

    public PasswordChangeAuditLogger(
            AuditWriter auditWriter, Clock clock, PlatformTransactionManager transactionManager) {
        this.auditWriter = auditWriter;
        this.clock = clock;
        this.failureTransactionTemplate = new TransactionTemplate(transactionManager);
        // 失败写操作审计必须在业务事务回滚后保留，因此显式使用 REQUIRES_NEW。
        this.failureTransactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /**
     * 写入修改本人密码成功审计：加入调用方业务事务，仅记录操作事实与其他会话失效数量。
     */
    public void recordSuccess(AuthContext operator, String sourceIp, int sessionsInvalidated) {
        auditWriter.writeOperationLog(new OperationLogCommand(
                now(),
                operator.userId(),
                operator.loginAccount(),
                sourceIp,
                AuditConstants.MODULE_AUTH,
                AuditConstants.OPERATION_CHANGE_PASSWORD,
                AuditConstants.TARGET_USER,
                String.valueOf(operator.userId()),
                operator.realName(),
                AuditConstants.RESULT_SUCCESS,
                "",
                "",
                "{\"sessionsInvalidated\":" + sessionsInvalidated + "}",
                ""));
    }

    /**
     * 写入修改本人密码失败审计：独立 REQUIRES_NEW 事务重试 3 次，失败记录 ERROR 与 P1-ALERT 且不抛出。
     */
    public void recordFailure(AuthContext operator, String sourceIp, String failureReason) {
        OperationLogCommand command = new OperationLogCommand(
                now(),
                operator.userId(),
                operator.loginAccount(),
                sourceIp,
                AuditConstants.MODULE_AUTH,
                AuditConstants.OPERATION_CHANGE_PASSWORD,
                AuditConstants.TARGET_USER,
                String.valueOf(operator.userId()),
                operator.realName(),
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
                            "P1-ALERT 修改本人密码失败操作审计写入重试 {} 次仍失败",
                            FAILURE_AUDIT_MAX_ATTEMPTS,
                            exception);
                } else {
                    LOGGER.warn("修改本人密码失败操作审计写入失败，准备重试 attempt={}", attempt);
                }
            }
        }
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.MILLIS);
    }
}
