package com.riccon.rbac.audit.application.export;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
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
import com.riccon.rbac.audit.domain.AuditEnumCodec;
import com.riccon.rbac.audit.domain.AuditError;
import com.riccon.rbac.audit.domain.AuditOperationException;
import com.riccon.rbac.platform.domain.AuthContext;

import tools.jackson.databind.ObjectMapper;

/**
 * 审计导出留痕记录器：开始导出成功审计使用独立 REQUIRES_NEW 事务首次加 3 次重试，
 * 仍失败按失败关闭抛出 170003；预检拒绝/流中断失败审计重试失败仅记录 ERROR 与 P1-ALERT，不覆盖原响应。
 */
@Component
public class AuditExportAuditLogger {

    private static final Logger LOGGER = LoggerFactory.getLogger(AuditExportAuditLogger.class);
    private static final int MAX_ATTEMPTS = 4;
    private static final long RETRY_BASE_MILLIS = 10L;
    private static final long RETRY_TOTAL_BUDGET_MILLIS = 500L;
    private static final int MODULE_AUDIT = 7;
    private static final ZoneOffset BUSINESS_OFFSET = ZoneOffset.ofHours(8);
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

    private final AuditWriter auditWriter;
    private final Clock clock;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate independentTransactionTemplate;

    public AuditExportAuditLogger(
            AuditWriter auditWriter,
            Clock clock,
            ObjectMapper objectMapper,
            PlatformTransactionManager transactionManager) {
        this.auditWriter = auditWriter;
        this.clock = clock;
        this.objectMapper = objectMapper;
        this.independentTransactionTemplate = new TransactionTemplate(transactionManager);
        // 导出留痕独立于业务事务，失败关闭或拒绝类响应不得回滚导出行为，因此显式使用 REQUIRES_NEW。
        this.independentTransactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /** 写入开始导出成功审计；4 次尝试均失败抛出 170003 且不开始流式输出。 */
    public void recordStartSuccess(
            AuthContext operator, String sourceIp, AuditExportType type, String extraInfo) {
        OperationLogCommand command = command(
                operator, sourceIp, type, extraInfo, AuditConstants.RESULT_SUCCESS, "");
        execute(command, type, true);
    }

    /** 写入导出失败审计；4 次尝试均失败仅记录 ERROR 与 P1-ALERT，不抛出。 */
    public void recordFailure(
            AuthContext operator,
            String sourceIp,
            AuditExportType type,
            String extraInfo,
            String failureReason) {
        OperationLogCommand command = command(
                operator, sourceIp, type, extraInfo, AuditConstants.RESULT_FAILURE,
                failureReason == null ? "" : failureReason);
        execute(command, type, false);
    }

    /** 返回仅包含导出类型的基础条件 JSON，用于请求体或参数尚未解析的失败审计。 */
    public String baseConditions(AuditExportType type) {
        Map<String, Object> conditions = new LinkedHashMap<>();
        conditions.put("exportType", type.name());
        return serialize(conditions);
    }

    /** 序列化操作审计导出条件为紧凑 JSON，含非空筛选字段与时间范围。 */
    public String operationConditions(AuditExportType type, OperationLogExportQuery query) {
        Map<String, Object> conditions = new LinkedHashMap<>();
        conditions.put("exportType", type.name());
        putTimeRange(conditions, query.startTime(), query.endTime());
        putIfPresent(conditions, "operatorAccount", query.operatorAccount());
        if (query.moduleType() != null) {
            conditions.put("moduleType", AuditEnumCodec.moduleTypeName(query.moduleType()));
        }
        if (query.operationType() != null) {
            conditions.put("operationType", AuditEnumCodec.operationTypeName(query.operationType()));
        }
        if (query.resultStatus() != null) {
            conditions.put("resultStatus", AuditEnumCodec.resultStatusName(query.resultStatus()));
        }
        return serialize(conditions);
    }

    /** 序列化登录日志导出条件为紧凑 JSON，含非空筛选字段与时间范围。 */
    public String loginConditions(AuditExportType type, LoginLogExportQuery query) {
        Map<String, Object> conditions = new LinkedHashMap<>();
        conditions.put("exportType", type.name());
        putTimeRange(conditions, query.startTime(), query.endTime());
        putIfPresent(conditions, "loginAccount", query.loginAccount());
        putIfPresent(conditions, "sourceIp", query.sourceIp());
        if (query.resultStatus() != null) {
            conditions.put("resultStatus", AuditEnumCodec.resultStatusName(query.resultStatus()));
        }
        if (query.eventType() != null) {
            conditions.put("eventType", AuditEnumCodec.eventTypeName(query.eventType()));
        }
        return serialize(conditions);
    }

    private OperationLogCommand command(
            AuthContext operator,
            String sourceIp,
            AuditExportType type,
            String extraInfo,
            int resultStatus,
            String failureReason) {
        return new OperationLogCommand(
                LocalDateTime.now(clock).truncatedTo(ChronoUnit.MILLIS),
                operator.userId(),
                operator.loginAccount(),
                sourceIp,
                MODULE_AUDIT,
                AuditConstants.OPERATION_EXPORT,
                AuditConstants.TARGET_AUDIT_LOG,
                "",
                type.name(),
                resultStatus,
                "",
                "",
                extraInfo == null ? "" : extraInfo,
                failureReason);
    }

    private void execute(OperationLogCommand command, AuditExportType type, boolean failClosed) {
        long startedNanos = System.nanoTime();
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                independentTransactionTemplate.executeWithoutResult(status -> auditWriter.writeOperationLog(command));
                return;
            } catch (RuntimeException exception) {
                long elapsedMillis = (System.nanoTime() - startedNanos) / 1_000_000L;
                boolean budgetExhausted = elapsedMillis >= RETRY_TOTAL_BUDGET_MILLIS;
                if (attempt == MAX_ATTEMPTS || budgetExhausted) {
                    LOGGER.error(
                            "[P1-ALERT] 审计导出{}审计写入 {} 次尝试仍失败 exportType={}",
                            failClosed ? "开始" : "失败", attempt, type.name(), exception);
                    break;
                }
                LOGGER.warn(
                        "审计导出审计写入失败，准备重试 attempt={} exportType={} failClosed={}",
                        attempt, type.name(), failClosed);
                if (!sleepBeforeRetry(attempt, exception, failClosed, type)) {
                    break;
                }
            }
        }
        if (failClosed) {
            throw new AuditOperationException(AuditError.EXPORT_FAILED);
        }
    }

    private boolean sleepBeforeRetry(
            int attempt, RuntimeException lastException, boolean failClosed, AuditExportType type) {
        try {
            Thread.sleep(RETRY_BASE_MILLIS * attempt);
            return true;
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            LOGGER.error(
                    "[P1-ALERT] 审计导出{}审计写入重试被中断 exportType={} attempts={}",
                    failClosed ? "开始" : "失败", type.name(), attempt, lastException);
            return false;
        }
    }

    private void putTimeRange(Map<String, Object> conditions, LocalDateTime startTime, LocalDateTime endTime) {
        if (startTime != null) {
            conditions.put("startTime", startTime.atOffset(BUSINESS_OFFSET).format(TIME_FORMATTER));
        }
        if (endTime != null) {
            conditions.put("endTime", endTime.atOffset(BUSINESS_OFFSET).format(TIME_FORMATTER));
        }
    }

    private void putIfPresent(Map<String, Object> conditions, String key, String value) {
        if (value != null) {
            conditions.put(key, value);
        }
    }

    private String serialize(Map<String, Object> conditions) {
        return objectMapper.writeValueAsString(conditions);
    }
}
