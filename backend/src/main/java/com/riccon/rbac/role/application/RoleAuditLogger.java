package com.riccon.rbac.role.application;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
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
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.role.domain.Role;

import tools.jackson.databind.ObjectMapper;

/**
 * 角色操作审计记录器：成功审计随业务事务提交，失败审计独立事务最多重试 3 次。
 * MODULE_ROLE 固定为 3（DB-RBAC-001 audit_operation_log.module_type 编码），写审计经 IF-AUDIT-07 公开接口。
 */
@Component
public class RoleAuditLogger {

    private static final Logger LOGGER = LoggerFactory.getLogger(RoleAuditLogger.class);
    private static final int MODULE_ROLE = 3;
    private static final int FAILURE_AUDIT_MAX_ATTEMPTS = 3;

    private final AuditWriter auditWriter;
    private final Clock clock;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate failureTransactionTemplate;

    public RoleAuditLogger(
            AuditWriter auditWriter,
            Clock clock,
            ObjectMapper objectMapper,
            PlatformTransactionManager transactionManager) {
        this.auditWriter = auditWriter;
        this.clock = clock;
        this.objectMapper = objectMapper;
        this.failureTransactionTemplate = new TransactionTemplate(transactionManager);
        this.failureTransactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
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
                MODULE_ROLE,
                operationType,
                AuditConstants.TARGET_ROLE,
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
                MODULE_ROLE,
                operationType,
                AuditConstants.TARGET_ROLE,
                targetId == null ? "" : targetId,
                targetName == null ? "" : targetName,
                AuditConstants.RESULT_FAILURE,
                serializeSnapshot(Map.of()),
                serializeSnapshot(Map.of()),
                "",
                failureReason == null ? "" : failureReason);
        for (int attempt = 1; attempt <= FAILURE_AUDIT_MAX_ATTEMPTS; attempt++) {
            try {
                failureTransactionTemplate.executeWithoutResult(status -> auditWriter.writeOperationLog(command));
                return;
            } catch (RuntimeException exception) {
                if (attempt == FAILURE_AUDIT_MAX_ATTEMPTS) {
                    LOGGER.error(
                            "P1-ALERT 角色失败操作审计写入重试 {} 次仍失败 operationType={} targetId={}",
                            FAILURE_AUDIT_MAX_ATTEMPTS,
                            operationType,
                            targetId,
                            exception);
                } else {
                    LOGGER.warn("角色失败操作审计写入失败，准备重试 attempt={} operationType={}", attempt, operationType);
                }
            }
        }
    }

    public Map<String, Object> snapshot(Role role) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("roleId", String.valueOf(role.id()));
        snapshot.put("roleName", role.roleName());
        snapshot.put("roleCode", role.roleCode());
        snapshot.put("enableStatus", role.enableStatus().label());
        snapshot.put("dataScopeType", role.dataScopeType().label());
        snapshot.put("remark", role.remark());
        snapshot.put("isBuiltin", role.builtin());
        snapshot.put("version", role.version());
        return snapshot;
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.MILLIS);
    }

    private String serializeSnapshot(Map<String, Object> snapshot) {
        if (snapshot == null || snapshot.isEmpty()) {
            return "{}";
        }
        return objectMapper.writeValueAsString(snapshot);
    }
}
