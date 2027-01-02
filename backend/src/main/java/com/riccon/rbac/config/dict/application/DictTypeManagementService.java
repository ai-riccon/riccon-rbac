package com.riccon.rbac.config.dict.application;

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
import com.riccon.rbac.config.dict.domain.DictEnableStatus;
import com.riccon.rbac.config.dict.domain.DictError;
import com.riccon.rbac.config.dict.domain.DictItemRepository;
import com.riccon.rbac.config.dict.domain.DictPolicy;
import com.riccon.rbac.config.dict.domain.DictRuleException;
import com.riccon.rbac.config.dict.domain.DictType;
import com.riccon.rbac.config.dict.domain.DictTypeRepository;
import com.riccon.rbac.platform.application.IdempotencyResult;
import com.riccon.rbac.platform.application.IdempotencyService;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * 字典类型管理应用服务：编排新增/编辑/删除字典类型用例，校验编码唯一不可改与存在字典项删除约束，
 * 执行幂等、事务内成功审计与独立事务失败审计。
 */
@Service
public class DictTypeManagementService {

    private static final Logger LOGGER = LoggerFactory.getLogger(DictTypeManagementService.class);
    private static final int LOCK_RETRY_MAX_ATTEMPTS = 3;
    private static final long LOCK_RETRY_BASE_MILLIS = 20L;
    private static final String INTERFACE_CREATE = "IF-CONFIG-03";
    private static final String INTERFACE_UPDATE = "IF-CONFIG-04";
    private static final String INTERFACE_DELETE = "IF-CONFIG-05";

    private final DictTypeRepository dictTypeRepository;
    private final DictItemRepository dictItemRepository;
    private final IdempotencyService idempotencyService;
    private final DictAuditLogger auditLogger;
    private final Clock clock;

    public DictTypeManagementService(
            DictTypeRepository dictTypeRepository,
            DictItemRepository dictItemRepository,
            IdempotencyService idempotencyService,
            DictAuditLogger auditLogger,
            Clock clock) {
        this.dictTypeRepository = dictTypeRepository;
        this.dictItemRepository = dictItemRepository;
        this.idempotencyService = idempotencyService;
        this.auditLogger = auditLogger;
        this.clock = clock;
    }

    /**
     * 新增字典类型：校验编码唯一且非空、名称必填与状态默认启用，幂等执行并将成功审计纳入业务事务。
     */
    public IdempotencyResult<DictTypeIdVersionView> createDictType(
            AuthContext operator,
            String sourceIp,
            String dictCode,
            String dictName,
            String enableStatusText,
            String remark,
            String idempotencyKey) {
        String targetName = dictName == null ? "" : dictName;
        try {
            DictRequestParser.validateTypeCode(dictCode);
            DictRequestParser.validateTypeName(dictName);
            DictEnableStatus enableStatus = DictRequestParser.parseCreateStatus(enableStatusText);
            String normalizedRemark = DictRequestParser.normalizeRemark(remark);
            Map<String, Object> fingerprint = new LinkedHashMap<>();
            fingerprint.put("dictCode", dictCode);
            fingerprint.put("dictName", dictName);
            fingerprint.put("enableStatus", enableStatus.label());
            fingerprint.put("remark", normalizedRemark);
            return executeWithLockRetry(INTERFACE_CREATE, () -> idempotencyService.execute(
                    INTERFACE_CREATE, idempotencyKey, operator.userId(), fingerprint,
                    DictTypeIdVersionView.class,
                    () -> executeCreate(operator, sourceIp, dictCode, dictName, enableStatus, normalizedRemark)));
        } catch (RuntimeException exception) {
            RuntimeException propagated = translate(exception);
            auditLogger.recordFailure(operator, sourceIp, AuditConstants.OPERATION_CREATE,
                    AuditConstants.TARGET_DICT_TYPE, "", targetName, failureReason(propagated));
            throw propagated;
        }
    }

    private DictTypeIdVersionView executeCreate(
            AuthContext operator,
            String sourceIp,
            String dictCode,
            String dictName,
            DictEnableStatus enableStatus,
            String remark) {
        if (dictTypeRepository.existsActiveByCode(dictCode)) {
            throw new DictRuleException(DictError.DICT_TYPE_CODE_EXISTS);
        }
        LocalDateTime now = now();
        DictType draft = new DictType(0L, dictCode, dictName, enableStatus, remark, 0, now);
        long dictTypeId;
        try {
            dictTypeId = dictTypeRepository.insert(draft);
        } catch (DuplicateKeyException exception) {
            throw new DictRuleException(DictError.DICT_TYPE_CODE_EXISTS);
        }
        DictType created = new DictType(dictTypeId, dictCode, dictName, enableStatus, remark, 0, now);
        auditLogger.recordSuccess(operator, sourceIp, AuditConstants.OPERATION_CREATE,
                AuditConstants.TARGET_DICT_TYPE, dictTypeId, dictName, Map.of(), auditLogger.snapshotType(created));
        return new DictTypeIdVersionView(String.valueOf(dictTypeId), 0);
    }

    /**
     * 编辑字典类型：编码不可修改，按乐观锁版本更新名称/状态/备注并记录变更前后值审计。
     */
    public IdempotencyResult<DictTypeIdVersionView> updateDictType(
            AuthContext operator,
            String sourceIp,
            String dictTypeIdText,
            String dictCode,
            String dictName,
            String enableStatusText,
            String remark,
            Integer version,
            String idempotencyKey) {
        String targetId = dictTypeIdText == null ? "" : dictTypeIdText;
        String[] targetName = {dictName == null ? "" : dictName};
        try {
            long dictTypeId = DictRequestParser.parseTypeId(dictTypeIdText);
            if (dictCode != null && dictCode.length() > DictRequestParser.MAX_TYPE_CODE_LENGTH) {
                throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
            }
            DictRequestParser.validateTypeName(dictName);
            DictEnableStatus enableStatus = DictRequestParser.parseRequiredStatus(enableStatusText);
            int expectedVersion = DictRequestParser.requireVersion(version);
            String normalizedRemark = DictRequestParser.normalizeRemark(remark);
            Map<String, Object> fingerprint = new LinkedHashMap<>();
            fingerprint.put("dictTypeId", dictTypeIdText);
            fingerprint.put("dictCode", dictCode);
            fingerprint.put("dictName", dictName);
            fingerprint.put("enableStatus", enableStatus.label());
            fingerprint.put("remark", normalizedRemark);
            fingerprint.put("version", expectedVersion);
            return executeWithLockRetry(INTERFACE_UPDATE, () -> idempotencyService.execute(
                    INTERFACE_UPDATE, idempotencyKey, operator.userId(), fingerprint,
                    DictTypeIdVersionView.class,
                    () -> executeUpdate(operator, sourceIp, dictTypeId, dictCode, dictName,
                            enableStatus, normalizedRemark, expectedVersion, targetName)));
        } catch (RuntimeException exception) {
            RuntimeException propagated = translate(exception);
            auditLogger.recordFailure(operator, sourceIp, AuditConstants.OPERATION_UPDATE,
                    AuditConstants.TARGET_DICT_TYPE, targetId, targetName[0], failureReason(propagated));
            throw propagated;
        }
    }

    private DictTypeIdVersionView executeUpdate(
            AuthContext operator,
            String sourceIp,
            long dictTypeId,
            String dictCode,
            String dictName,
            DictEnableStatus enableStatus,
            String remark,
            int expectedVersion,
            String[] targetName) {
        DictType existing = dictTypeRepository.findActiveById(dictTypeId)
                .orElseThrow(() -> new BusinessException(ApiErrorCode.COMMON_NOT_FOUND));
        targetName[0] = existing.dictName();
        DictPolicy.validateTypeCodeUnchanged(existing.dictCode(), dictCode);
        if (existing.version() != expectedVersion) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        boolean updated = dictTypeRepository.updateInfo(
                dictTypeId, expectedVersion, dictName, enableStatus, remark, now());
        if (!updated) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        DictType updatedType = new DictType(
                dictTypeId, existing.dictCode(), dictName, enableStatus, remark,
                existing.version() + 1, existing.createTime());
        int operationType = statusChanged(existing.enableStatus(), enableStatus)
                ? statusOperationType(enableStatus)
                : AuditConstants.OPERATION_UPDATE;
        auditLogger.recordSuccess(operator, sourceIp, operationType, AuditConstants.TARGET_DICT_TYPE,
                dictTypeId, existing.dictName(), auditLogger.snapshotType(existing),
                auditLogger.snapshotType(updatedType));
        return new DictTypeIdVersionView(String.valueOf(dictTypeId), updatedType.version());
    }

    /**
     * 删除字典类型：锁定类型行后校验不存在未删除字典项，逻辑删除并记录删除审计。
     */
    public IdempotencyResult<Void> deleteDictType(
            AuthContext operator,
            String sourceIp,
            String dictTypeIdText,
            String versionText,
            String idempotencyKey) {
        String targetId = dictTypeIdText == null ? "" : dictTypeIdText;
        String[] targetName = {""};
        try {
            long dictTypeId = DictRequestParser.parseTypeId(dictTypeIdText);
            int expectedVersion = DictRequestParser.parseVersionText(versionText);
            Map<String, Object> fingerprint = new LinkedHashMap<>();
            fingerprint.put("dictTypeId", dictTypeIdText);
            fingerprint.put("version", expectedVersion);
            return executeWithLockRetry(INTERFACE_DELETE, () -> idempotencyService.execute(
                    INTERFACE_DELETE, idempotencyKey, operator.userId(), fingerprint, Void.class, () -> {
                        executeDelete(operator, sourceIp, dictTypeId, expectedVersion, targetName);
                        return null;
                    }));
        } catch (RuntimeException exception) {
            RuntimeException propagated = translate(exception);
            auditLogger.recordFailure(operator, sourceIp, AuditConstants.OPERATION_DELETE,
                    AuditConstants.TARGET_DICT_TYPE, targetId, targetName[0], failureReason(propagated));
            throw propagated;
        }
    }

    private void executeDelete(
            AuthContext operator,
            String sourceIp,
            long dictTypeId,
            int expectedVersion,
            String[] targetName) {
        DictType existing = dictTypeRepository.findActiveByIdForUpdate(dictTypeId)
                .orElseThrow(() -> new BusinessException(ApiErrorCode.COMMON_NOT_FOUND));
        targetName[0] = existing.dictName();
        if (existing.version() != expectedVersion) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        DictPolicy.validateTypeHasNoItems(dictItemRepository.countActiveByType(dictTypeId));
        if (!dictTypeRepository.logicalDelete(dictTypeId, expectedVersion, now())) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        Map<String, Object> changeAfter = new LinkedHashMap<>();
        changeAfter.put("dictTypeId", String.valueOf(dictTypeId));
        changeAfter.put("isDeleted", true);
        changeAfter.put("deleteToken", String.valueOf(dictTypeId));
        auditLogger.recordSuccess(operator, sourceIp, AuditConstants.OPERATION_DELETE,
                AuditConstants.TARGET_DICT_TYPE, dictTypeId, existing.dictName(),
                auditLogger.snapshotType(existing), changeAfter);
    }

    private boolean statusChanged(DictEnableStatus before, DictEnableStatus after) {
        return before != after;
    }

    private int statusOperationType(DictEnableStatus status) {
        return status == DictEnableStatus.ENABLED
                ? AuditConstants.OPERATION_ENABLE
                : AuditConstants.OPERATION_DISABLE;
    }

    private <T> T executeWithLockRetry(String interfaceCode, Supplier<T> action) {
        for (int attempt = 1; ; attempt++) {
            try {
                return action.get();
            } catch (PessimisticLockingFailureException exception) {
                if (attempt >= LOCK_RETRY_MAX_ATTEMPTS) {
                    throw exception;
                }
                LOGGER.warn("字典类型写操作数据库锁冲突，准备重试 attempt={} interface={}",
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
        if (exception instanceof DictRuleException ruleException) {
            return new DictOperationException(ruleException.getError());
        }
        return exception;
    }

    private String failureReason(RuntimeException exception) {
        if (exception instanceof DictOperationException
                || exception instanceof DictRuleException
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
