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
import com.riccon.rbac.config.dict.domain.DictItem;
import com.riccon.rbac.config.dict.domain.DictItemRepository;
import com.riccon.rbac.config.dict.domain.DictRuleException;
import com.riccon.rbac.config.dict.domain.DictTypeRepository;
import com.riccon.rbac.platform.application.IdempotencyResult;
import com.riccon.rbac.platform.application.IdempotencyService;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * 字典项管理应用服务：编排新增/编辑/删除字典项用例，校验同类型值唯一、标签/值必填、显示顺序正整数，
 * 执行幂等、事务内成功审计与独立事务失败审计。
 */
@Service
public class DictItemManagementService {

    private static final Logger LOGGER = LoggerFactory.getLogger(DictItemManagementService.class);
    private static final int LOCK_RETRY_MAX_ATTEMPTS = 3;
    private static final long LOCK_RETRY_BASE_MILLIS = 20L;
    private static final String INTERFACE_CREATE = "IF-CONFIG-07";
    private static final String INTERFACE_UPDATE = "IF-CONFIG-08";
    private static final String INTERFACE_DELETE = "IF-CONFIG-09";

    private final DictTypeRepository dictTypeRepository;
    private final DictItemRepository dictItemRepository;
    private final IdempotencyService idempotencyService;
    private final DictAuditLogger auditLogger;
    private final Clock clock;

    public DictItemManagementService(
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
     * 新增字典项：校验同类型下值唯一与标签/值/显示顺序/状态规则，锁定所属类型行后写入并记录成功审计。
     */
    public IdempotencyResult<DictItemIdVersionView> createDictItem(
            AuthContext operator,
            String sourceIp,
            String dictTypeIdText,
            String itemValue,
            String itemLabel,
            Integer displayOrder,
            String enableStatusText,
            String idempotencyKey) {
        String targetName = itemLabel == null ? "" : itemLabel;
        try {
            long dictTypeId = DictRequestParser.parseTypeId(dictTypeIdText);
            DictRequestParser.validateItemValue(itemValue);
            DictRequestParser.validateItemLabel(itemLabel);
            DictRequestParser.validateDisplayOrder(displayOrder);
            DictEnableStatus enableStatus = DictRequestParser.parseCreateStatus(enableStatusText);
            Map<String, Object> fingerprint = new LinkedHashMap<>();
            fingerprint.put("dictTypeId", dictTypeIdText);
            fingerprint.put("itemValue", itemValue);
            fingerprint.put("itemLabel", itemLabel);
            fingerprint.put("displayOrder", displayOrder);
            fingerprint.put("enableStatus", enableStatus.label());
            return executeWithLockRetry(INTERFACE_CREATE, () -> idempotencyService.execute(
                    INTERFACE_CREATE, idempotencyKey, operator.userId(), fingerprint,
                    DictItemIdVersionView.class,
                    () -> executeCreate(operator, sourceIp, dictTypeId, itemValue, itemLabel,
                            displayOrder, enableStatus)));
        } catch (RuntimeException exception) {
            RuntimeException propagated = translate(exception);
            auditLogger.recordFailure(operator, sourceIp, AuditConstants.OPERATION_CREATE,
                    AuditConstants.TARGET_DICT_ITEM, "", targetName, failureReason(propagated));
            throw propagated;
        }
    }

    private DictItemIdVersionView executeCreate(
            AuthContext operator,
            String sourceIp,
            long dictTypeId,
            String itemValue,
            String itemLabel,
            int displayOrder,
            DictEnableStatus enableStatus) {
        dictTypeRepository.findActiveByIdForUpdate(dictTypeId)
                .orElseThrow(() -> new BusinessException(ApiErrorCode.COMMON_NOT_FOUND));
        if (dictItemRepository.existsActiveByValue(dictTypeId, itemValue, null)) {
            throw new DictRuleException(DictError.DICT_ITEM_VALUE_EXISTS);
        }
        LocalDateTime now = now();
        DictItem draft = new DictItem(
                0L, dictTypeId, itemValue, itemLabel, displayOrder, enableStatus, 0, now);
        long dictItemId;
        try {
            dictItemId = dictItemRepository.insert(draft);
        } catch (DuplicateKeyException exception) {
            throw new DictRuleException(DictError.DICT_ITEM_VALUE_EXISTS);
        }
        DictItem created = new DictItem(
                dictItemId, dictTypeId, itemValue, itemLabel, displayOrder, enableStatus, 0, now);
        auditLogger.recordSuccess(operator, sourceIp, AuditConstants.OPERATION_CREATE,
                AuditConstants.TARGET_DICT_ITEM, dictItemId, itemLabel, Map.of(),
                auditLogger.snapshotItem(created));
        return new DictItemIdVersionView(String.valueOf(dictItemId), 0);
    }

    /**
     * 编辑字典项：校验同类型值唯一（排除自身）、乐观锁版本并记录变更前后值审计。
     */
    public IdempotencyResult<DictItemIdVersionView> updateDictItem(
            AuthContext operator,
            String sourceIp,
            String dictItemIdText,
            String itemValue,
            String itemLabel,
            Integer displayOrder,
            String enableStatusText,
            Integer version,
            String idempotencyKey) {
        String targetId = dictItemIdText == null ? "" : dictItemIdText;
        String[] targetName = {itemLabel == null ? "" : itemLabel};
        try {
            long dictItemId = DictRequestParser.parseItemId(dictItemIdText);
            DictRequestParser.validateItemValue(itemValue);
            DictRequestParser.validateItemLabel(itemLabel);
            DictRequestParser.validateDisplayOrder(displayOrder);
            DictEnableStatus enableStatus = DictRequestParser.parseRequiredStatus(enableStatusText);
            int expectedVersion = DictRequestParser.requireVersion(version);
            Map<String, Object> fingerprint = new LinkedHashMap<>();
            fingerprint.put("dictItemId", dictItemIdText);
            fingerprint.put("itemValue", itemValue);
            fingerprint.put("itemLabel", itemLabel);
            fingerprint.put("displayOrder", displayOrder);
            fingerprint.put("enableStatus", enableStatus.label());
            fingerprint.put("version", expectedVersion);
            return executeWithLockRetry(INTERFACE_UPDATE, () -> idempotencyService.execute(
                    INTERFACE_UPDATE, idempotencyKey, operator.userId(), fingerprint,
                    DictItemIdVersionView.class,
                    () -> executeUpdate(operator, sourceIp, dictItemId, itemValue, itemLabel,
                            displayOrder, enableStatus, expectedVersion, targetName)));
        } catch (RuntimeException exception) {
            RuntimeException propagated = translate(exception);
            auditLogger.recordFailure(operator, sourceIp, AuditConstants.OPERATION_UPDATE,
                    AuditConstants.TARGET_DICT_ITEM, targetId, targetName[0], failureReason(propagated));
            throw propagated;
        }
    }

    private DictItemIdVersionView executeUpdate(
            AuthContext operator,
            String sourceIp,
            long dictItemId,
            String itemValue,
            String itemLabel,
            int displayOrder,
            DictEnableStatus enableStatus,
            int expectedVersion,
            String[] targetName) {
        DictItem existing = dictItemRepository.findActiveById(dictItemId)
                .orElseThrow(() -> new BusinessException(ApiErrorCode.COMMON_NOT_FOUND));
        targetName[0] = existing.itemLabel();
        if (existing.version() != expectedVersion) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        if (dictItemRepository.existsActiveByValue(existing.dictTypeId(), itemValue, existing.id())) {
            throw new DictRuleException(DictError.DICT_ITEM_VALUE_EXISTS);
        }
        boolean updated = dictItemRepository.updateInfo(
                dictItemId, expectedVersion, itemValue, itemLabel, displayOrder, enableStatus, now());
        if (!updated) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        DictItem updatedItem = new DictItem(
                dictItemId, existing.dictTypeId(), itemValue, itemLabel, displayOrder, enableStatus,
                existing.version() + 1, existing.createTime());
        int operationType = existing.enableStatus() != enableStatus
                ? (enableStatus == DictEnableStatus.ENABLED
                        ? AuditConstants.OPERATION_ENABLE
                        : AuditConstants.OPERATION_DISABLE)
                : AuditConstants.OPERATION_UPDATE;
        auditLogger.recordSuccess(operator, sourceIp, operationType, AuditConstants.TARGET_DICT_ITEM,
                dictItemId, existing.itemLabel(), auditLogger.snapshotItem(existing),
                auditLogger.snapshotItem(updatedItem));
        return new DictItemIdVersionView(String.valueOf(dictItemId), updatedItem.version());
    }

    /**
     * 删除字典项：按乐观锁版本逻辑删除并记录删除前值审计。
     */
    public IdempotencyResult<Void> deleteDictItem(
            AuthContext operator,
            String sourceIp,
            String dictItemIdText,
            String versionText,
            String idempotencyKey) {
        String targetId = dictItemIdText == null ? "" : dictItemIdText;
        String[] targetName = {""};
        try {
            long dictItemId = DictRequestParser.parseItemId(dictItemIdText);
            int expectedVersion = DictRequestParser.parseVersionText(versionText);
            Map<String, Object> fingerprint = new LinkedHashMap<>();
            fingerprint.put("dictItemId", dictItemIdText);
            fingerprint.put("version", expectedVersion);
            return executeWithLockRetry(INTERFACE_DELETE, () -> idempotencyService.execute(
                    INTERFACE_DELETE, idempotencyKey, operator.userId(), fingerprint, Void.class, () -> {
                        executeDelete(operator, sourceIp, dictItemId, expectedVersion, targetName);
                        return null;
                    }));
        } catch (RuntimeException exception) {
            RuntimeException propagated = translate(exception);
            auditLogger.recordFailure(operator, sourceIp, AuditConstants.OPERATION_DELETE,
                    AuditConstants.TARGET_DICT_ITEM, targetId, targetName[0], failureReason(propagated));
            throw propagated;
        }
    }

    private void executeDelete(
            AuthContext operator,
            String sourceIp,
            long dictItemId,
            int expectedVersion,
            String[] targetName) {
        DictItem existing = dictItemRepository.findActiveById(dictItemId)
                .orElseThrow(() -> new BusinessException(ApiErrorCode.COMMON_NOT_FOUND));
        targetName[0] = existing.itemLabel();
        if (existing.version() != expectedVersion) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        if (!dictItemRepository.logicalDelete(dictItemId, expectedVersion, now())) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        Map<String, Object> changeAfter = new LinkedHashMap<>();
        changeAfter.put("dictItemId", String.valueOf(dictItemId));
        changeAfter.put("isDeleted", true);
        changeAfter.put("deleteToken", String.valueOf(dictItemId));
        auditLogger.recordSuccess(operator, sourceIp, AuditConstants.OPERATION_DELETE,
                AuditConstants.TARGET_DICT_ITEM, dictItemId, existing.itemLabel(),
                auditLogger.snapshotItem(existing), changeAfter);
    }

    private <T> T executeWithLockRetry(String interfaceCode, Supplier<T> action) {
        for (int attempt = 1; ; attempt++) {
            try {
                return action.get();
            } catch (PessimisticLockingFailureException exception) {
                if (attempt >= LOCK_RETRY_MAX_ATTEMPTS) {
                    throw exception;
                }
                LOGGER.warn("字典项写操作数据库锁冲突，准备重试 attempt={} interface={}",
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
