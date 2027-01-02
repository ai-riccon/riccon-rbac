package com.riccon.rbac.config.param.application;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.stereotype.Service;

import com.riccon.rbac.audit.api.AuditConstants;
import com.riccon.rbac.config.param.domain.Param;
import com.riccon.rbac.config.param.domain.ParamEnableStatus;
import com.riccon.rbac.config.param.domain.ParamError;
import com.riccon.rbac.config.param.domain.ParamRepository;
import com.riccon.rbac.config.param.domain.ParamRuleException;
import com.riccon.rbac.platform.application.IdempotencyResult;
import com.riccon.rbac.platform.application.IdempotencyService;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * 参数管理应用服务：编排新增/编辑/启停/删除参数用例，执行幂等、乐观锁版本条件更新、
 * 事务内成功审计与独立事务失败审计。
 */
@Service
public class ParamManagementService {

    private static final Logger LOGGER = LoggerFactory.getLogger(ParamManagementService.class);
    private static final int LOCK_RETRY_MAX_ATTEMPTS = 3;
    private static final long LOCK_RETRY_BASE_MILLIS = 20L;
    private static final String INTERFACE_CREATE = "IF-CONFIG-13";
    private static final String INTERFACE_UPDATE = "IF-CONFIG-14";
    private static final String INTERFACE_STATUS = "IF-CONFIG-15";
    private static final String INTERFACE_DELETE = "IF-CONFIG-16";

    private final ParamRepository paramRepository;
    private final IdempotencyService idempotencyService;
    private final ParamAuditLogger auditLogger;
    private final Clock clock;

    public ParamManagementService(
            ParamRepository paramRepository,
            IdempotencyService idempotencyService,
            ParamAuditLogger auditLogger,
            Clock clock) {
        this.paramRepository = paramRepository;
        this.idempotencyService = idempotencyService;
        this.auditLogger = auditLogger;
        this.clock = clock;
    }

    /**
     * 新增参数：校验编码唯一且非空、名称与参数值必填、状态默认启用，幂等执行并将成功审计纳入业务事务。
     */
    public IdempotencyResult<ParamIdVersionView> createParam(
            AuthContext operator,
            String sourceIp,
            String paramCode,
            String paramName,
            String paramValue,
            String enableStatusText,
            String remark,
            String idempotencyKey) {
        String targetName = paramName == null ? "" : paramName;
        try {
            ParamRequestParser.validateCode(paramCode);
            ParamRequestParser.validateName(paramName);
            ParamRequestParser.validateValue(paramValue);
            ParamEnableStatus enableStatus = ParamRequestParser.parseCreateStatus(enableStatusText);
            String normalizedRemark = ParamRequestParser.normalizeRemark(remark);
            Map<String, Object> fingerprint = new LinkedHashMap<>();
            fingerprint.put("paramCode", paramCode);
            fingerprint.put("paramName", paramName);
            fingerprint.put("paramValue", paramValue);
            fingerprint.put("enableStatus", enableStatus.label());
            fingerprint.put("remark", normalizedRemark);
            return executeWithLockRetry(INTERFACE_CREATE, () -> idempotencyService.execute(
                    INTERFACE_CREATE, idempotencyKey, operator.userId(), fingerprint,
                    ParamIdVersionView.class,
                    () -> executeCreate(operator, sourceIp, paramCode, paramName, paramValue,
                            enableStatus, normalizedRemark)));
        } catch (RuntimeException exception) {
            RuntimeException propagated = translate(exception);
            auditLogger.recordFailure(operator, sourceIp, AuditConstants.OPERATION_CREATE,
                    "", targetName, failureReason(propagated));
            throw propagated;
        }
    }

    private ParamIdVersionView executeCreate(
            AuthContext operator,
            String sourceIp,
            String paramCode,
            String paramName,
            String paramValue,
            ParamEnableStatus enableStatus,
            String remark) {
        if (paramRepository.existsActiveByCode(paramCode)) {
            throw new ParamRuleException(ParamError.PARAM_CODE_EXISTS);
        }
        LocalDateTime now = now();
        Param draft = new Param(0L, paramCode, paramName, paramValue, enableStatus, remark, 0, now);
        long paramId;
        try {
            paramId = paramRepository.insert(draft);
        } catch (DuplicateKeyException exception) {
            throw new ParamRuleException(ParamError.PARAM_CODE_EXISTS);
        }
        Param created = new Param(paramId, paramCode, paramName, paramValue, enableStatus, remark, 0, now);
        auditLogger.recordSuccess(operator, sourceIp, AuditConstants.OPERATION_CREATE, paramId, paramName,
                Map.of(), auditLogger.snapshotParam(created));
        return new ParamIdVersionView(String.valueOf(paramId), 0);
    }

    /**
     * 编辑参数：编码不可修改，更新名称/参数值与备注，按乐观锁版本条件更新并记录变更前后值审计。
     */
    public IdempotencyResult<ParamIdVersionView> updateParam(
            AuthContext operator,
            String sourceIp,
            String paramIdText,
            String paramCode,
            String paramName,
            String paramValue,
            String remark,
            Integer version,
            String idempotencyKey) {
        String targetId = paramIdText == null ? "" : paramIdText;
        String[] targetName = {paramName == null ? "" : paramName};
        try {
            long paramId = ParamRequestParser.parseParamId(paramIdText);
            ParamRequestParser.validateOptionalCodeLength(paramCode);
            ParamRequestParser.validateName(paramName);
            ParamRequestParser.validateValue(paramValue);
            int expectedVersion = ParamRequestParser.requireVersion(version);
            String normalizedRemark = ParamRequestParser.normalizeRemark(remark);
            Map<String, Object> fingerprint = new LinkedHashMap<>();
            fingerprint.put("paramId", paramIdText);
            fingerprint.put("paramCode", paramCode);
            fingerprint.put("paramName", paramName);
            fingerprint.put("paramValue", paramValue);
            fingerprint.put("remark", normalizedRemark);
            fingerprint.put("version", expectedVersion);
            return executeWithLockRetry(INTERFACE_UPDATE, () -> idempotencyService.execute(
                    INTERFACE_UPDATE, idempotencyKey, operator.userId(), fingerprint,
                    ParamIdVersionView.class,
                    () -> executeUpdate(operator, sourceIp, paramId, paramCode, paramName, paramValue,
                            normalizedRemark, expectedVersion, targetName)));
        } catch (RuntimeException exception) {
            RuntimeException propagated = translate(exception);
            auditLogger.recordFailure(operator, sourceIp, AuditConstants.OPERATION_UPDATE,
                    targetId, targetName[0], failureReason(propagated));
            throw propagated;
        }
    }

    private ParamIdVersionView executeUpdate(
            AuthContext operator,
            String sourceIp,
            long paramId,
            String paramCode,
            String paramName,
            String paramValue,
            String remark,
            int expectedVersion,
            String[] targetName) {
        Param existing = paramRepository.findActiveById(paramId)
                .orElseThrow(() -> new BusinessException(ApiErrorCode.COMMON_NOT_FOUND));
        targetName[0] = existing.paramName();
        ParamRequestParser.validateCodeUnchanged(existing.paramCode(), paramCode);
        if (existing.version() != expectedVersion) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        boolean updated = paramRepository.updateInfo(
                paramId, expectedVersion, paramName, paramValue, remark, now());
        if (!updated) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        Param updatedParam = new Param(
                paramId, existing.paramCode(), paramName, paramValue, existing.enableStatus(),
                remark, existing.version() + 1, existing.createTime());
        auditLogger.recordSuccess(operator, sourceIp, AuditConstants.OPERATION_UPDATE, paramId,
                existing.paramName(), auditLogger.snapshotParam(existing), auditLogger.snapshotParam(updatedParam));
        return new ParamIdVersionView(String.valueOf(paramId), updatedParam.version());
    }

    /**
     * 启用或停用参数：目标状态与当前相同不改变数据并返回当前版本；发生变化时版本加 1 并记录前后状态审计。
     */
    public IdempotencyResult<ParamStatusResultView> updateParamStatus(
            AuthContext operator,
            String sourceIp,
            String paramIdText,
            String enableStatusText,
            Integer version,
            String idempotencyKey) {
        String targetId = paramIdText == null ? "" : paramIdText;
        String[] targetName = {""};
        try {
            long paramId = ParamRequestParser.parseParamId(paramIdText);
            ParamEnableStatus targetStatus = ParamRequestParser.parseRequiredStatus(enableStatusText);
            int expectedVersion = ParamRequestParser.requireVersion(version);
            Map<String, Object> fingerprint = new LinkedHashMap<>();
            fingerprint.put("paramId", paramIdText);
            fingerprint.put("enableStatus", targetStatus.label());
            fingerprint.put("version", expectedVersion);
            return executeWithLockRetry(INTERFACE_STATUS, () -> idempotencyService.execute(
                    INTERFACE_STATUS, idempotencyKey, operator.userId(), fingerprint,
                    ParamStatusResultView.class,
                    () -> executeStatus(operator, sourceIp, paramId, targetStatus, expectedVersion, targetName)));
        } catch (RuntimeException exception) {
            RuntimeException propagated = translate(exception);
            auditLogger.recordFailure(operator, sourceIp, AuditConstants.OPERATION_UPDATE,
                    targetId, targetName[0], failureReason(propagated));
            throw propagated;
        }
    }

    private ParamStatusResultView executeStatus(
            AuthContext operator,
            String sourceIp,
            long paramId,
            ParamEnableStatus targetStatus,
            int expectedVersion,
            String[] targetName) {
        Param existing = paramRepository.findActiveById(paramId)
                .orElseThrow(() -> new BusinessException(ApiErrorCode.COMMON_NOT_FOUND));
        targetName[0] = existing.paramName();
        if (existing.version() != expectedVersion) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        int operationType = targetStatus == ParamEnableStatus.ENABLED
                ? AuditConstants.OPERATION_ENABLE
                : AuditConstants.OPERATION_DISABLE;
        if (existing.enableStatus() == targetStatus) {
            auditLogger.recordSuccess(operator, sourceIp, operationType, paramId, existing.paramName(),
                    auditLogger.snapshotParam(existing), auditLogger.snapshotParam(existing));
            return new ParamStatusResultView(String.valueOf(paramId), targetStatus.label(), existing.version());
        }
        boolean updated = paramRepository.updateStatus(paramId, expectedVersion, targetStatus, now());
        if (!updated) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        Param updatedParam = new Param(
                paramId, existing.paramCode(), existing.paramName(), existing.paramValue(), targetStatus,
                existing.remark(), existing.version() + 1, existing.createTime());
        auditLogger.recordSuccess(operator, sourceIp, operationType, paramId, existing.paramName(),
                auditLogger.snapshotParam(existing), auditLogger.snapshotParam(updatedParam));
        return new ParamStatusResultView(String.valueOf(paramId), targetStatus.label(), updatedParam.version());
    }

    /**
     * 删除参数：按乐观锁版本逻辑删除写 delete_token=id，并记录删除前值与删除标记审计。
     */
    public IdempotencyResult<Void> deleteParam(
            AuthContext operator,
            String sourceIp,
            String paramIdText,
            String versionText,
            String idempotencyKey) {
        String targetId = paramIdText == null ? "" : paramIdText;
        String[] targetName = {""};
        try {
            long paramId = ParamRequestParser.parseParamId(paramIdText);
            int expectedVersion = ParamRequestParser.parseVersionText(versionText);
            Map<String, Object> fingerprint = new LinkedHashMap<>();
            fingerprint.put("paramId", paramIdText);
            fingerprint.put("version", expectedVersion);
            return executeWithLockRetry(INTERFACE_DELETE, () -> idempotencyService.execute(
                    INTERFACE_DELETE, idempotencyKey, operator.userId(), fingerprint, Void.class, () -> {
                        executeDelete(operator, sourceIp, paramId, expectedVersion, targetName);
                        return null;
                    }));
        } catch (RuntimeException exception) {
            RuntimeException propagated = translate(exception);
            auditLogger.recordFailure(operator, sourceIp, AuditConstants.OPERATION_DELETE,
                    targetId, targetName[0], failureReason(propagated));
            throw propagated;
        }
    }

    private void executeDelete(
            AuthContext operator,
            String sourceIp,
            long paramId,
            int expectedVersion,
            String[] targetName) {
        Param existing = paramRepository.findActiveById(paramId)
                .orElseThrow(() -> new BusinessException(ApiErrorCode.COMMON_NOT_FOUND));
        targetName[0] = existing.paramName();
        if (existing.version() != expectedVersion) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        if (!paramRepository.logicalDelete(paramId, expectedVersion, now())) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        Map<String, Object> changeAfter = new LinkedHashMap<>();
        changeAfter.put("paramId", String.valueOf(paramId));
        changeAfter.put("isDeleted", true);
        changeAfter.put("deleteToken", String.valueOf(paramId));
        auditLogger.recordSuccess(operator, sourceIp, AuditConstants.OPERATION_DELETE, paramId,
                existing.paramName(), auditLogger.snapshotParam(existing), changeAfter);
    }

    private <T> T executeWithLockRetry(String interfaceCode, Supplier<T> action) {
        for (int attempt = 1; ; attempt++) {
            try {
                return action.get();
            } catch (PessimisticLockingFailureException exception) {
                if (attempt >= LOCK_RETRY_MAX_ATTEMPTS) {
                    throw exception;
                }
                LOGGER.warn("参数写操作数据库锁冲突，准备重试 attempt={} interface={}",
                        attempt, interfaceCode);
                try {
                    Thread.sleep(LOCK_RETRY_BASE_MILLIS * attempt);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw exception;
                }
            }
        }
    }

    private RuntimeException translate(RuntimeException exception) {
        if (exception instanceof ParamRuleException ruleException) {
            return new ParamOperationException(ruleException.getError());
        }
        return exception;
    }

    private String failureReason(RuntimeException exception) {
        if (exception instanceof ParamOperationException
                || exception instanceof ParamRuleException
                || exception instanceof BusinessException) {
            String message = exception.getMessage();
            return message == null || message.isBlank() ? "" : message;
        }
        return exception.getClass().getSimpleName();
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.MILLIS);
    }
}
