package com.riccon.rbac.audit.application.query;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

import org.springframework.stereotype.Component;

import com.riccon.rbac.audit.domain.AuditEnumCodec;
import com.riccon.rbac.audit.domain.AuditLoginLog;
import com.riccon.rbac.audit.domain.AuditMasker;
import com.riccon.rbac.audit.domain.AuditOperationLog;

/**
 * 审计领域记录到接口视图的转换器：统一执行展示层脱敏、枚举编码转换与 UTC+8 ISO 8601 时间格式化。
 */
@Component
public class AuditLogViewAssembler {

    private static final ZoneOffset BUSINESS_OFFSET = ZoneOffset.ofHours(8);
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ISO_OFFSET_DATE_TIME;
    private static final int TARGET_TYPE_USER = 1;

    private final AuditSnapshotMasker snapshotMasker;

    public AuditLogViewAssembler(AuditSnapshotMasker snapshotMasker) {
        this.snapshotMasker = snapshotMasker;
    }

    /** 转换操作审计记录为默认脱敏列表项视图。 */
    public OperationLogItemView toOperationItem(AuditOperationLog log) {
        String targetName = log.targetType() == TARGET_TYPE_USER
                ? AuditMasker.maskUserTargetName(log.targetName())
                : log.targetName();
        return new OperationLogItemView(
                String.valueOf(log.id()),
                formatTime(log.operateTime()),
                String.valueOf(log.operatorId()),
                AuditMasker.maskLoginAccount(log.operatorAccount()),
                log.sourceIp(),
                AuditEnumCodec.moduleTypeName(log.moduleType()),
                AuditEnumCodec.operationTypeName(log.operationType()),
                AuditEnumCodec.targetTypeName(log.targetType()),
                log.targetId(),
                targetName,
                AuditEnumCodec.resultStatusName(log.resultStatus()),
                snapshotMasker.maskSnapshot(log.changeBefore()),
                snapshotMasker.maskSnapshot(log.changeAfter()),
                snapshotMasker.maskSnapshot(log.extraInfo()),
                log.failureReason());
    }

    /** 转换登录日志为默认脱敏列表项视图。 */
    public LoginLogItemView toLoginItem(AuditLoginLog log) {
        return new LoginLogItemView(
                String.valueOf(log.id()),
                formatTime(log.operateTime()),
                AuditMasker.maskLoginAccount(log.loginAccount()),
                AuditEnumCodec.eventTypeName(log.eventType()),
                log.sourceIp(),
                AuditEnumCodec.resultStatusName(log.resultStatus()),
                log.failureReason(),
                String.valueOf(log.operatorId()),
                AuditMasker.maskLoginAccount(log.operatorAccount()));
    }

    /** 将业务时间格式化为带 +08:00 偏移的 ISO 8601 字符串。 */
    public String formatTime(LocalDateTime time) {
        return time.atOffset(BUSINESS_OFFSET).format(TIME_FORMATTER);
    }
}
