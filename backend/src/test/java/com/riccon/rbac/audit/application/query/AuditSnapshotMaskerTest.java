package com.riccon.rbac.audit.application.query;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.ObjectMapper;

/**
 * 审计快照脱敏单元测试：账号与姓名按规则递归脱敏并保留 JSON 非敏感字段。
 */
class AuditSnapshotMaskerTest {

    private final AuditSnapshotMasker masker = new AuditSnapshotMasker(new ObjectMapper());

    @Test
    void maskSnapshotMasksAccountAndNameFieldsRecursively() {
        String raw = "{\"loginAccount\":\"zhangsan\",\"operatorAccount\":\"admin\","
                + "\"realName\":\"张三\",\"targetName\":\"李四\",\"roleIds\":[\"1\"],"
                + "\"nested\":{\"operatorAccount\":\"ab\"}}";

        String masked = masker.maskSnapshot(raw);

        assertThat(masked)
                .contains("\"loginAccount\":\"z***n\"")
                .contains("\"operatorAccount\":\"a***n\"")
                .contains("\"realName\":\"张*\"")
                .contains("\"targetName\":\"李*\"")
                .contains("\"roleIds\":[\"1\"]")
                .contains("\"nested\":{\"operatorAccount\":\"***\"}")
                .doesNotContain("zhangsan", "admin", "张三", "李四", "\"ab\"");
    }

    @Test
    void maskSnapshotReturnsEmptyForBlankAndKeepsInvalidText() {
        assertThat(masker.maskSnapshot(null)).isEmpty();
        assertThat(masker.maskSnapshot("   ")).isEmpty();
        assertThat(masker.maskSnapshot("plain-text")).isEqualTo("plain-text");
    }
}
