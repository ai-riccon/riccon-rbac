package com.riccon.rbac.audit.application.query;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;

import com.riccon.rbac.audit.domain.AuditCursor;
import com.riccon.rbac.audit.domain.AuditEnumCodec;
import com.riccon.rbac.audit.domain.AuditError;
import com.riccon.rbac.audit.domain.AuditOperationException;

/**
 * 审计查询参数解析器：统一处理 ISO 8601 时间、枚举、长度、分页偏移上限与复合游标校验。
 */
final class AuditQueryParser {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final int MAX_FILTER_LENGTH = 64;
    private static final int DEFAULT_PAGE_NUM = 1;
    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 200;
    private static final long MAX_OFFSET = 10_000L;
    private static final Pattern POSITIVE_ID = Pattern.compile("^[1-9][0-9]*$");

    private AuditQueryParser() {
    }

    /** 解析操作审计查询参数；时间非法/枚举非法/长度超限返回 100001，时间倒置返回 170001，分页非法返回 170002。 */
    static OperationLogQuery parseOperationLogQuery(
            String startTimeText,
            String endTimeText,
            String operatorAccountText,
            String moduleTypeText,
            String operationTypeText,
            String resultStatusText,
            String pageNumText,
            String pageSizeText,
            String cursorText) {
        LocalDateTime startTime = parseOptionalTime(startTimeText);
        LocalDateTime endTime = parseOptionalTime(endTimeText);
        validateTimeRange(startTime, endTime);
        String operatorAccount = normalizeOptional(operatorAccountText);
        Integer moduleType = AuditEnumCodec.parseModuleType(moduleTypeText);
        Integer operationType = AuditEnumCodec.parseOperationType(operationTypeText);
        Integer resultStatus = AuditEnumCodec.parseResultStatus(resultStatusText);
        Paging paging = parsePaging(pageNumText, pageSizeText, cursorText);
        return new OperationLogQuery(
                startTime, endTime, operatorAccount, moduleType, operationType, resultStatus,
                paging.pageSize(), paging.offset(), paging.cursorTime(), paging.cursorId(), paging.cursorMode());
    }

    /** 解析登录日志查询参数；校验口径与操作审计查询一致。 */
    static LoginLogQuery parseLoginLogQuery(
            String startTimeText,
            String endTimeText,
            String loginAccountText,
            String sourceIpText,
            String resultStatusText,
            String eventTypeText,
            String pageNumText,
            String pageSizeText,
            String cursorText) {
        LocalDateTime startTime = parseOptionalTime(startTimeText);
        LocalDateTime endTime = parseOptionalTime(endTimeText);
        validateTimeRange(startTime, endTime);
        String loginAccount = normalizeOptional(loginAccountText);
        String sourceIp = normalizeOptional(sourceIpText);
        Integer resultStatus = AuditEnumCodec.parseResultStatus(resultStatusText);
        Integer eventType = AuditEnumCodec.parseEventType(eventTypeText);
        Paging paging = parsePaging(pageNumText, pageSizeText, cursorText);
        return new LoginLogQuery(
                startTime, endTime, loginAccount, sourceIp, resultStatus, eventType,
                paging.pageSize(), paging.offset(), paging.cursorTime(), paging.cursorId(), paging.cursorMode());
    }

    /** 解析完整账号查看请求的操作时间，要求带时区偏移并转换为业务时区 LocalDateTime。 */
    static LocalDateTime parseOperateTime(String text) {
        if (text == null || text.isBlank()) {
            throw new AuditOperationException(AuditError.INVALID_PARAM);
        }
        try {
            return OffsetDateTime.parse(text.trim()).atZoneSameInstant(BUSINESS_ZONE).toLocalDateTime();
        } catch (DateTimeParseException exception) {
            throw new AuditOperationException(AuditError.INVALID_PARAM);
        }
    }

    /** 解析日志标识十进制字符串，非正数或超长返回 100001。 */
    static long parseLogId(String text) {
        if (text == null || !POSITIVE_ID.matcher(text.trim()).matches()) {
            throw new AuditOperationException(AuditError.INVALID_PARAM);
        }
        try {
            return Long.parseLong(text.trim());
        } catch (NumberFormatException exception) {
            throw new AuditOperationException(AuditError.INVALID_PARAM);
        }
    }

    private static Paging parsePaging(String pageNumText, String pageSizeText, String cursorText) {
        boolean pageNumProvided = pageNumText != null && !pageNumText.isBlank();
        int pageNum = parseIntegerOrDefault(pageNumText, DEFAULT_PAGE_NUM);
        if (pageNum < 1) {
            throw new AuditOperationException(AuditError.INVALID_PARAM);
        }
        int pageSize = parseIntegerOrDefault(pageSizeText, DEFAULT_PAGE_SIZE);
        if (pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
            throw new AuditOperationException(AuditError.INVALID_PARAM);
        }
        if (cursorText != null && !cursorText.isBlank()) {
            if (pageNumProvided && pageNum > 1) {
                throw new AuditOperationException(AuditError.PAGINATION_INVALID);
            }
            AuditCursor.Position position = AuditCursor.decode(cursorText);
            return new Paging(pageSize, 0, position.operateTime(), position.logId(), true);
        }
        long offset = (long) (pageNum - 1) * pageSize;
        if (offset > MAX_OFFSET) {
            throw new AuditOperationException(AuditError.PAGINATION_INVALID);
        }
        return new Paging(pageSize, (int) offset, null, null, false);
    }

    private static LocalDateTime parseOptionalTime(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        return parseOperateTime(text);
    }

    private static void validateTimeRange(LocalDateTime startTime, LocalDateTime endTime) {
        if (startTime != null && endTime != null && !startTime.isBefore(endTime)) {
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

    private static int parseIntegerOrDefault(String raw, int defaultValue) {
        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException exception) {
            throw new AuditOperationException(AuditError.INVALID_PARAM);
        }
    }

    private record Paging(
            int pageSize, int offset, LocalDateTime cursorTime, Long cursorId, boolean cursorMode) {
    }
}
