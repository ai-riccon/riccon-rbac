package com.riccon.rbac.audit.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

/**
 * 审计复合游标编解码单元测试：往返保真且非法令牌统一返回 170002。
 */
class AuditCursorTest {

    @Test
    void encodeThenDecodeReturnsOperateTimeAndLogId() {
        LocalDateTime time = LocalDateTime.of(2026, 12, 2, 11, 0, 0, 123_000_000);
        String token = AuditCursor.encode(time, 2000000000000000200L);

        AuditCursor.Position position = AuditCursor.decode(token);

        assertThat(position.operateTime()).isEqualTo(time);
        assertThat(position.logId()).isEqualTo(2000000000000000200L);
    }

    @Test
    void decodeRejectsMalformedCursorWithPaginationError() {
        for (String invalid : new String[] {null, "", "invalid-cursor", "djF8bm90LWEtdGltZXwx"}) {
            assertThatThrownBy(() -> AuditCursor.decode(invalid))
                    .isInstanceOfSatisfying(AuditOperationException.class,
                            exception -> assertThat(exception.getCode()).isEqualTo(170002));
        }
    }
}
