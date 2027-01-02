package com.riccon.rbac.config.dict.application;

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
import com.riccon.rbac.config.dict.domain.DictItem;
import com.riccon.rbac.config.dict.domain.DictType;
import com.riccon.rbac.platform.domain.AuthContext;

import tools.jackson.databind.ObjectMapper;

/**
 * 字典管理操作审计记录：成功审计加入业务事务，失败审计使用 REQUIRES_NEW 独立事务重试 3 次并记录 P1-ALERT。
 * MODULE_CONFIG 固定为 6（DB-RBAC-001 module_type 编码）；写入凭证为 IF-AUDIT-07 公开接口。
 */
@Component
public class DictAuditLogger {

    private static final Logger LOGGER = LoggerFactory.getLogger(DictAuditLogger.class);
    private static final int MODULE_CONFIG = 6;
    private static final int FAILURE_AUDIT_MAX_ATTEMPTS = 3;

    private final AuditWriter auditWriter;
    private final Clock clock;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate failureTransactionTemplate;

    public DictAuditLogger(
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
     * 写入字典管理成功操作审计，加入当前业务事务以随业务提交或回滚。
     */
    public void recordSuccess(
            AuthContext operator,
            String sourceIp,
            int operationType,
            int targetType,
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
                targetType,
                String.valueOf(targetId),
                targetName == null ? "" : targetName,
                AuditConstants.RESULT_SUCCESS,
                serializeSnapshot(changeBefore),
                serializeSnapshot(changeAfter),
                "",
                ""));
    }

    /**
     * 写入字典管理失败操作审计，使用 REQUIRES_NEW 独立事务重试 3 次，仍失败记录 P1-ALERT 且不抛出。
     */
    public void recordFailure(
            AuthContext operator,
            String sourceIp,
            int operationType,
            int targetType,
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
                targetType,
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
                            "P1-ALERT 字典失败操作审计写入重试 {} 次仍失败 operationType={} targetType={} targetId={}",
                            FAILURE_AUDIT_MAX_ATTEMPTS,
                            operationType,
                            targetType,
                            targetId,
                            exception);
                } else {
                    LOGGER.warn("字典失败操作审计写入失败，准备重试 attempt={} operationType={}",
                            attempt, operationType);
                }
            }
        }
    }

    public Map<String, Object> snapshotType(DictType type) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("dictTypeId", String.valueOf(type.id()));
        snapshot.put("dictCode", type.dictCode());
        snapshot.put("dictName", type.dictName());
        snapshot.put("enableStatus", type.enableStatus().label());
        snapshot.put("remark", type.remark());
        snapshot.put("version", type.version());
        return snapshot;
    }

    public Map<String, Object> snapshotItem(DictItem item) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("dictItemId", String.valueOf(item.id()));
        snapshot.put("dictTypeId", String.valueOf(item.dictTypeId()));
        snapshot.put("itemValue", item.itemValue());
        snapshot.put("itemLabel", item.itemLabel());
        snapshot.put("displayOrder", item.displayOrder());
        snapshot.put("enableStatus", item.enableStatus().label());
        snapshot.put("version", item.version());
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
