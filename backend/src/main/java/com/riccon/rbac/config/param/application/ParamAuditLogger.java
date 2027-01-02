package com.riccon.rbac.config.param.application;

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
import com.riccon.rbac.config.param.domain.Param;
import com.riccon.rbac.platform.domain.AuthContext;

import tools.jackson.databind.ObjectMapper;

/**
 * 参数管理操作审计记录：成功审计加入业务事务，失败审计使用 REQUIRES_NEW 独立事务重试 3 次并记录 P1-ALERT。
 * 模块编码固定 MODULE_CONFIG=6、对象类型 TARGET_PARAM=7；参数值仅写入审计变更快照，不写入应用日志。
 */
@Component
public class ParamAuditLogger {

    private static final Logger LOGGER = LoggerFactory.getLogger(ParamAuditLogger.class);
    private static final int MODULE_CONFIG = 6;
    private static final int TARGET_PARAM = 7;
    private static final int FAILURE_AUDIT_MAX_ATTEMPTS = 3;

    private final AuditWriter auditWriter;
    private final Clock clock;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate failureTransactionTemplate;

    public ParamAuditLogger(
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

    /**
     * 写入参数管理成功操作审计，加入当前业务事务以随业务提交或回滚。
     */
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
                MODULE_CONFIG,
                operationType,
                TARGET_PARAM,
                String.valueOf(targetId),
                targetName == null ? "" : targetName,
                AuditConstants.RESULT_SUCCESS,
                serializeSnapshot(changeBefore),
                serializeSnapshot(changeAfter),
                "",
                ""));
    }

    /**
     * 写入参数管理失败操作审计，使用 REQUIRES_NEW 独立事务重试 3 次，仍失败记录 P1-ALERT 且不抛出。
     */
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
                MODULE_CONFIG,
                operationType,
                TARGET_PARAM,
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
                            "P1-ALERT 参数失败操作审计写入重试 {} 次仍失败 operationType={} targetId={}",
                            FAILURE_AUDIT_MAX_ATTEMPTS,
                            operationType,
                            targetId,
                            exception);
                } else {
                    LOGGER.warn("参数失败操作审计写入失败，准备重试 attempt={} operationType={}",
                            attempt, operationType);
                }
            }
        }
    }

    public Map<String, Object> snapshotParam(Param param) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("paramId", String.valueOf(param.id()));
        snapshot.put("paramCode", param.paramCode());
        snapshot.put("paramName", param.paramName());
        snapshot.put("paramValue", param.paramValue());
        snapshot.put("enableStatus", param.enableStatus().label());
        snapshot.put("remark", param.remark());
        snapshot.put("version", param.version());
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
