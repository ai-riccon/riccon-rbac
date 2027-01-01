package com.riccon.rbac.dept.application;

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
import com.riccon.rbac.dept.domain.DeptNode;
import com.riccon.rbac.platform.domain.AuthContext;

import tools.jackson.databind.ObjectMapper;

/**
 * 部门操作审计记录器：成功审计加入业务本地事务；失败审计在业务事务回滚后以独立事务最多重试 3 次。
 * MODULE_DEPT 固定为 5（DB-RBAC-001 模块类型编码），审计写入仅经 IF-AUDIT-07 公开接口。
 */
@Component
public class DeptAuditLogger {

    private static final Logger LOGGER = LoggerFactory.getLogger(DeptAuditLogger.class);
    private static final int MODULE_DEPT = 5;
    private static final int FAILURE_AUDIT_MAX_ATTEMPTS = 3;

    private final AuditWriter auditWriter;
    private final Clock clock;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate failureTransactionTemplate;

    public DeptAuditLogger(
            AuditWriter auditWriter,
            Clock clock,
            ObjectMapper objectMapper,
            PlatformTransactionManager transactionManager) {
        this.auditWriter = auditWriter;
        this.clock = clock;
        this.objectMapper = objectMapper;
        this.failureTransactionTemplate = new TransactionTemplate(transactionManager);
        // 管理写失败审计须在主业务事务回滚后独立持久化，故显式使用 REQUIRES_NEW。
        this.failureTransactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /**
     * 写入部门操作成功审计，加入调用方当前业务事务（随业务提交或回滚）。
     *
     * @param operator 操作人认证上下文
     * @param sourceIp 来源地址
     * @param operationType 操作类型（AuditConstants.OPERATION_*）
     * @param targetId 目标部门标识
     * @param targetName 目标部门名称
     * @param changeBefore 变更前快照（可为空）
     * @param changeAfter 变更后快照（可为空）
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
                MODULE_DEPT,
                operationType,
                AuditConstants.TARGET_DEPT,
                String.valueOf(targetId),
                targetName == null ? "" : targetName,
                AuditConstants.RESULT_SUCCESS,
                serializeSnapshot(changeBefore),
                serializeSnapshot(changeAfter),
                "",
                ""));
    }

    /**
     * 写入部门操作失败审计：使用独立 REQUIRES_NEW 事务最多重试 3 次，仍失败记录 ERROR 与 P1-ALERT 日志且不再抛出。
     *
     * @param operator 操作人认证上下文
     * @param sourceIp 来源地址
     * @param operationType 操作类型
     * @param targetId 目标部门标识（无法识别时为空串）
     * @param targetName 目标部门名称（无法识别时为空串）
     * @param failureReason 失败原因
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
                MODULE_DEPT,
                operationType,
                AuditConstants.TARGET_DEPT,
                targetId == null ? "" : targetId,
                targetName == null ? "" : targetName,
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
                            "P1-ALERT 部门失败操作审计写入重试 {} 次仍失败 operationType={} targetId={}",
                            FAILURE_AUDIT_MAX_ATTEMPTS,
                            operationType,
                            targetId,
                            exception);
                } else {
                    LOGGER.warn("部门失败操作审计写入失败，准备重试 attempt={} operationType={}", attempt, operationType);
                }
            }
        }
    }

    /**
     * 生成部门节点审计快照（camelCase 字段，稳定键顺序）。
     *
     * @param node 部门节点
     * @return 可序列化的有序快照
     */
    public Map<String, Object> snapshot(DeptNode node) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("deptId", String.valueOf(node.id()));
        snapshot.put("parentId", String.valueOf(node.parentId()));
        snapshot.put("deptName", node.deptName());
        snapshot.put("displayOrder", node.displayOrder());
        snapshot.put("remark", node.remark());
        snapshot.put("isRoot", node.root());
        snapshot.put("version", node.version());
        return snapshot;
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
