package com.riccon.rbac.audit.application.export;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;

import com.riccon.rbac.audit.domain.AuditEnumCodec;
import com.riccon.rbac.audit.domain.AuditError;
import com.riccon.rbac.audit.domain.AuditOperationException;

/**
 * 审计导出参数解析器：校验请求体存在、时间范围成对提供与 366 天跨度、筛选长度及枚举编码。
 */
final class AuditExportParser {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final int MAX_FILTER_LENGTH = 64;
    private static final Duration MAX_TIME_SPAN = Duration.ofDays(366);

    private AuditExportParser() {
    }

    /** 解析操作审计导出条件；请求体缺失/格式/枚举非法返回 100001，时间范围非法返回 170001。 */
    static OperationLogExportQuery parseOperationQuery(OperationLogExportCriteria criteria) {
        if (criteria == null) {
            throw new AuditOperationException(AuditError.INVALID_PARAM);
        }
        LocalDateTime startTime = parseOptionalTime(criteria.startTime());
        LocalDateTime endTime = parseOptionalTime(criteria.endTime());
        validateTimeRange(startTime, endTime);
        String operatorAccount = normalizeOptional(criteria.operatorAccount());
        Integer moduleType = AuditEnumCodec.parseModuleType(criteria.moduleType());
        Integer operationType = AuditEnumCodec.parseOperationType(criteria.operationType());
        Integer resultStatus = AuditEnumCodec.parseResultStatus(criteria.resultStatus());
        return new OperationLogExportQuery(
                startTime, endTime, operatorAccount, moduleType, operationType, resultStatus);
    }

    /** 解析登录日志导出条件；校验口径与操作审计导出一致。 */
    static LoginLogExportQuery parseLoginQuery(LoginLogExportCriteria criteria) {
        if (criteria == null) {
            throw new AuditOperationException(AuditError.INVALID_PARAM);
        }
        LocalDateTime startTime = parseOptionalTime(criteria.startTime());
        LocalDateTime endTime = parseOptionalTime(criteria.endTime());
        validateTimeRange(startTime, endTime);
        String loginAccount = normalizeOptional(criteria.loginAccount());
        String sourceIp = normalizeOptional(criteria.sourceIp());
        Integer resultStatus = AuditEnumCodec.parseResultStatus(criteria.resultStatus());
        Integer eventType = AuditEnumCodec.parseEventType(criteria.eventType());
        return new LoginLogExportQuery(startTime, endTime, loginAccount, sourceIp, resultStatus, eventType);
    }

    private static LocalDateTime parseOptionalTime(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return OffsetDateTime.parse(text.trim()).atZoneSameInstant(BUSINESS_ZONE).toLocalDateTime();
        } catch (DateTimeParseException exception) {
            throw new AuditOperationException(AuditError.INVALID_PARAM);
        }
    }

    private static void validateTimeRange(LocalDateTime startTime, LocalDateTime endTime) {
        if ((startTime == null) != (endTime == null)) {
            throw new AuditOperationException(AuditError.TIME_RANGE_INVALID);
        }
        if (startTime == null) {
            return;
        }
        if (!startTime.isBefore(endTime)
                || Duration.between(startTime, endTime).compareTo(MAX_TIME_SPAN) > 0) {
            throw new AuditOperationException(AuditError.TIME_RANGE_INVALID);
        }
    }

    private static String normalizeOptional(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.length() > MAX_FILTER_LENGTH) {
            throw new AuditOperationException(AuditError.INVALID_PARAM);
        }
        return trimmed;
    }
}
