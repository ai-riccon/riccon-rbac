package com.riccon.rbac.audit.domain;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Base64;

/**
 * 审计复合游标编解码：以 operateTime + logId 生成不可解析即拒绝的游标令牌。
 */
public final class AuditCursor {

    private static final String PREFIX = "v1";
    private static final String SEPARATOR = "|";
    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss.SSS").withResolverStyle(ResolverStyle.STRICT);

    private AuditCursor() {
    }

    /** 将操作时间与日志主键编码为 URL 安全的游标令牌。 */
    public static String encode(LocalDateTime operateTime, long logId) {
        String payload = PREFIX + SEPARATOR + operateTime.format(FORMATTER) + SEPARATOR + logId;
        return Base64.getUrlEncoder().withoutPadding().encodeToString(payload.getBytes(StandardCharsets.UTF_8));
    }

    /** 解析游标令牌；格式非法、时间非法或主键非正均抛出 170002。 */
    public static Position decode(String token) {
        if (token == null || token.isBlank()) {
            throw new AuditOperationException(AuditError.PAGINATION_INVALID);
        }
        try {
            String decoded = new String(Base64.getUrlDecoder().decode(token.trim()), StandardCharsets.UTF_8);
            String[] parts = decoded.split("\\|", -1);
            if (parts.length != 3 || !PREFIX.equals(parts[0])) {
                throw new AuditOperationException(AuditError.PAGINATION_INVALID);
            }
            LocalDateTime operateTime = LocalDateTime.parse(parts[1], FORMATTER);
            long logId = Long.parseLong(parts[2]);
            if (logId <= 0L) {
                throw new AuditOperationException(AuditError.PAGINATION_INVALID);
            }
            return new Position(operateTime, logId);
        } catch (IllegalArgumentException | DateTimeParseException exception) {
            throw new AuditOperationException(AuditError.PAGINATION_INVALID);
        }
    }

    /** 游标定位的排序键值。 */
    public record Position(LocalDateTime operateTime, long logId) {
    }
}
