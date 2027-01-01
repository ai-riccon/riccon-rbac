package com.riccon.rbac.menu.application;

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
import com.riccon.rbac.menu.domain.MenuNode;
import com.riccon.rbac.platform.domain.AuthContext;

import tools.jackson.databind.ObjectMapper;

/**
 * 菜单操作审计记录器：成功审计随业务事务提交，失败审计独立事务最多重试 3 次。
 * MODULE_MENU 固定为 4（DB-RBAC-001 模块类型编码），写审计经 IF-AUDIT-07 公开接口。
 */
@Component
public class MenuAuditLogger {

    private static final Logger LOGGER = LoggerFactory.getLogger(MenuAuditLogger.class);
    private static final int MODULE_MENU = 4;
    private static final int FAILURE_AUDIT_MAX_ATTEMPTS = 3;

    private final AuditWriter auditWriter;
    private final Clock clock;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate failureTransactionTemplate;

    public MenuAuditLogger(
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
     * 写入菜单操作成功审计，随调用方业务事务提交或回滚。
     *
     * @param operator 操作人认证上下文
     * @param sourceIp 来源地址
     * @param operationType 操作类型（AuditConstants.OPERATION_*）
     * @param targetId 目标菜单节点标识
     * @param targetName 目标菜单节点名称
     * @param changeBefore 变更前快照，空时写 JSON 空对象
     * @param changeAfter 变更后快照，空时写 JSON 空对象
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
                MODULE_MENU,
                operationType,
                AuditConstants.TARGET_MENU,
                String.valueOf(targetId),
                targetName == null ? "" : targetName,
                AuditConstants.RESULT_SUCCESS,
                serializeSnapshot(changeBefore),
                serializeSnapshot(changeAfter),
                "",
                ""));
    }

    /**
     * 写入菜单操作失败审计：使用独立 REQUIRES_NEW 事务重试 3 次，失败记录 ERROR 与 P1-ALERT 日志但不抛出。
     *
     * @param operator 操作人认证上下文
     * @param sourceIp 来源地址
     * @param operationType 操作类型
     * @param targetId 目标标识，无法识别时为空串
     * @param targetName 目标名称，无法识别时为空串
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
                MODULE_MENU,
                operationType,
                AuditConstants.TARGET_MENU,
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
                            "P1-ALERT 菜单失败操作审计写入重试 {} 次仍失败 operationType={} targetId={}",
                            FAILURE_AUDIT_MAX_ATTEMPTS,
                            operationType,
                            targetId,
                            exception);
                } else {
                    LOGGER.warn("菜单失败操作审计写入失败，准备重试 attempt={} operationType={}", attempt, operationType);
                }
            }
        }
    }

    /**
     * 生成菜单节点审计快照（camelCase 字段，稳定顺序）。
     *
     * @param node 菜单节点
     * @return 快照字段映射
     */
    public Map<String, Object> snapshot(MenuNode node) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("menuId", String.valueOf(node.id()));
        snapshot.put("parentId", String.valueOf(node.parentId()));
        snapshot.put("menuName", node.menuName());
        snapshot.put("menuType", node.menuType().label());
        snapshot.put("permissionCode", node.permissionCode());
        snapshot.put("displayOrder", node.displayOrder());
        snapshot.put("enableStatus", node.enableStatus().label());
        snapshot.put("version", node.version());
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
