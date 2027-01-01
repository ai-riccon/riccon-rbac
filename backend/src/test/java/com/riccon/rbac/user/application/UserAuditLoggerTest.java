package com.riccon.rbac.user.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;

import com.riccon.rbac.audit.api.AuditWriter;
import com.riccon.rbac.user.domain.UserAccount;
import com.riccon.rbac.user.domain.UserEnableStatus;

import tools.jackson.databind.ObjectMapper;

class UserAuditLoggerTest {

    @Test
    void snapshotKeepsRealBusinessValuesAndNeverContainsPassword() {
        UserAuditLogger logger = new UserAuditLogger(
                mock(AuditWriter.class),
                Clock.fixed(Instant.parse("2027-01-01T02:00:00Z"), ZoneId.of("Asia/Shanghai")),
                new ObjectMapper(),
                mock(PlatformTransactionManager.class));
        UserAccount account = new UserAccount(
                7L, "zhangsan", "张三", 1L, UserEnableStatus.ENABLED, false, 2,
                LocalDateTime.of(2027, 1, 1, 10, 0), LocalDateTime.of(2027, 1, 1, 10, 0));
        var snapshot = logger.snapshot(account, List.of(3L));
        assertThat(snapshot.get("loginAccount")).isEqualTo("zhangsan");
        assertThat(snapshot.get("realName")).isEqualTo("张三");
        assertThat(snapshot.get("roleIds")).isEqualTo(List.of("3"));
        assertThat(snapshot).doesNotContainKeys("password", "passwordHash", "initialPassword");
        assertThat(logger.targetName(account)).isEqualTo("张三");
    }
}
