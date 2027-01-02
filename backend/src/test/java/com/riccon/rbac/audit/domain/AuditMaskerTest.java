package com.riccon.rbac.audit.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * 审计展示脱敏规则单元测试：账号保留首末字符、长度不足 3 全部 ***，姓名保留姓氏其余 *。
 */
class AuditMaskerTest {

    @Test
    void maskLoginAccountKeepsFirstAndLastForLongAccounts() {
        assertThat(AuditMasker.maskLoginAccount("admin")).isEqualTo("a***n");
        assertThat(AuditMasker.maskLoginAccount("zhangsan")).isEqualTo("z***n");
        assertThat(AuditMasker.maskLoginAccount("abc")).isEqualTo("a***c");
    }

    @Test
    void maskLoginAccountMasksShortAccountsEntirely() {
        assertThat(AuditMasker.maskLoginAccount("ab")).isEqualTo("***");
        assertThat(AuditMasker.maskLoginAccount("a")).isEqualTo("***");
        assertThat(AuditMasker.maskLoginAccount("")).isEmpty();
        assertThat(AuditMasker.maskLoginAccount(null)).isEmpty();
    }

    @Test
    void maskRealNameKeepsFirstCharacterAndMasksRest() {
        assertThat(AuditMasker.maskRealName("张三")).isEqualTo("张*");
        assertThat(AuditMasker.maskRealName("测试用户")).isEqualTo("测***");
        assertThat(AuditMasker.maskRealName("张")).isEqualTo("张");
        assertThat(AuditMasker.maskRealName("")).isEmpty();
        assertThat(AuditMasker.maskRealName(null)).isEmpty();
    }

    @Test
    void maskUserTargetNameUsesNameRuleForNonNullSnapshot() {
        assertThat(AuditMasker.maskUserTargetName("张三")).isEqualTo("张*");
        assertThat(AuditMasker.maskUserTargetName("")).isEmpty();
        assertThat(AuditMasker.maskUserTargetName(null)).isEmpty();
    }
}
