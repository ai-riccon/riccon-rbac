package com.riccon.rbac.user.application;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
import com.riccon.rbac.user.domain.UserAccount;

import tools.jackson.databind.ObjectMapper;

/**
 * 用户操作审计记录器：成功审计加入当前业务事务；失败审计使用独立 REQUIRES_NEW 事务有限重试；
 * 查看用户完整信息成功/失败审计使用独立事务最多 4 次尝试并在失败时输出 P1-ALERT。
 */
@Component
public class UserAuditLogger {

    private static final Logger LOGGER = LoggerFactory.getLogger(UserAuditLogger.class);
    static final int MODULE_USER = 2;
    private static final int FAILURE_AUDIT_MAX_ATTEMPTS = 3;
    private static final int INDEPENDENT_AUDIT_MAX_ATTEMPTS = 4;

    private final AuditWriter auditWriter;
    private final Clock clock;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate independentTransactionTemplate;

    public UserAuditLogger(
            AuditWriter auditWriter,
            Clock clock,
            ObjectMapper objectMapper,
            PlatformTransactionManager transactionManager) {
        this.auditWriter = auditWriter;
        this.clock = clock;
        this.objectMapper = objectMapper;
        this.independentTransactionTemplate = new TransactionTemplate(transactionManager);
        this.independentTransactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public void recordSuccess(
            AuthContext operator,
            String sourceIp,
            int operationType,
            long targetId,
            String targetName,
            Map<String, Object> changeBefore,
            Map<String, Object> changeAfter) {
        auditWriter.writeOperationLog(new OperationLogCommand(
                now(),
                operator.userId(),
                operator.loginAccount(),
                sourceIp,
                MODULE_USER,
                operationType,
                AuditConstants.TARGET_USER,
                String.valueOf(targetId),
                targetName == null ? "" : targetName,
                AuditConstants.RESULT_SUCCESS,
                serializeSnapshot(changeBefore),
                serializeSnapshot(changeAfter),
                "",
                ""));
    }

    public void recordFailure(
            AuthContext operator,
            String sourceIp,
            int operationType,
            String targetId,
            String targetName,
            String failureReason) {
        OperationLogCommand command = new OperationLogCommand(
                now(),
                operator.userId(),
                operator.loginAccount(),
                sourceIp,
                MODULE_USER,
                operationType,
                AuditConstants.TARGET_USER,
                targetId == null ? "" : targetId,
                targetName == null ? "" : targetName,
                AuditConstants.RESULT_FAILURE,
                "",
                "",
                "",
                failureReason == null ? "" : failureReason);
        for (int attempt = 1; attempt <= FAILURE_AUDIT_MAX_ATTEMPTS; attempt++) {
            try {
                independentTransactionTemplate.executeWithoutResult(status -> auditWriter.writeOperationLog(command));
                return;
            } catch (RuntimeException exception) {
                if (attempt == FAILURE_AUDIT_MAX_ATTEMPTS) {
                    LOGGER.error(
                            "[P1-ALERT] 用户失败操作审计写入重试 {} 次仍失败 operationType={} targetId={}",
                            FAILURE_AUDIT_MAX_ATTEMPTS, operationType, targetId, exception);
                } else {
                    LOGGER.warn("用户失败操作审计写入失败，准备重试 attempt={} operationType={}", attempt, operationType);
                }
            }
        }
    }

    public void recordFullInfoSuccess(
            AuthContext operator, String sourceIp, long targetId, String targetName) {
        OperationLogCommand command = new OperationLogCommand(
                now(),
                operator.userId(),
                operator.loginAccount(),
                sourceIp,
                MODULE_USER,
                AuditConstants.OPERATION_VIEW_FULL_INFO,
                AuditConstants.TARGET_USER,
                String.valueOf(targetId),
                targetName == null ? "" : targetName,
                AuditConstants.RESULT_SUCCESS,
                "",
                "",
                "",
                "");
        for (int attempt = 1; attempt <= INDEPENDENT_AUDIT_MAX_ATTEMPTS; attempt++) {
            try {
                independentTransactionTemplate.executeWithoutResult(status -> auditWriter.writeOperationLog(command));
                return;
            } catch (RuntimeException exception) {
                if (attempt == INDEPENDENT_AUDIT_MAX_ATTEMPTS) {
                    LOGGER.error(
                            "[P1-ALERT] 查看用户完整信息成功审计写入 {} 次尝试仍失败 targetId={}",
                            INDEPENDENT_AUDIT_MAX_ATTEMPTS, targetId, exception);
                }
            }
        }
        throw new BusinessException(ApiErrorCode.COMMON_AUDIT_WRITE_FAILED);
    }

    public void recordFullInfoFailure(
            AuthContext operator,
            String sourceIp,
            String targetId,
            String targetName,
            String failureReason) {
        OperationLogCommand command = new OperationLogCommand(
                now(),
                operator.userId(),
                operator.loginAccount(),
                sourceIp,
                MODULE_USER,
                AuditConstants.OPERATION_VIEW_FULL_INFO,
                AuditConstants.TARGET_USER,
                targetId == null ? "" : targetId,
                targetName == null ? "" : targetName,
                AuditConstants.RESULT_FAILURE,
                "",
                "",
                "",
                failureReason == null ? "" : failureReason);
        for (int attempt = 1; attempt <= INDEPENDENT_AUDIT_MAX_ATTEMPTS; attempt++) {
            try {
                independentTransactionTemplate.executeWithoutResult(status -> auditWriter.writeOperationLog(command));
                return;
            } catch (RuntimeException exception) {
                if (attempt == INDEPENDENT_AUDIT_MAX_ATTEMPTS) {
                    LOGGER.error(
                            "[P1-ALERT] 查看用户完整信息失败审计写入 {} 次尝试仍失败 targetId={}",
                            INDEPENDENT_AUDIT_MAX_ATTEMPTS, targetId, exception);
                }
            }
        }
    }

    public Map<String, Object> snapshot(UserAccount account, List<Long> roleIds) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("userId", String.valueOf(account.id()));
        snapshot.put("loginAccount", account.loginAccount());
        snapshot.put("realName", account.realName());
        snapshot.put("deptId", String.valueOf(account.deptId()));
        snapshot.put("roleIds", roleIds == null ? List.of() : roleIds.stream().map(String::valueOf).toList());
        snapshot.put("enableStatus", account.enableStatus().label());
        snapshot.put("isInitialAdmin", account.initialAdmin());
        snapshot.put("version", account.version());
        return snapshot;
    }

    public String targetName(UserAccount account) {
        if (!account.realName().isEmpty()) {
            return account.realName();
        }
        return account.loginAccount();
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.MILLIS);
    }

    private String serializeSnapshot(Map<String, Object> snapshot) {
        if (snapshot == null || snapshot.isEmpty()) {
            return "";
        }
        return objectMapper.writeValueAsString(snapshot);
    }
}
