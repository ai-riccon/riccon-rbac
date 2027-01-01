package com.riccon.rbac.auth.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * 账号与姓名脱敏领域规则单元测试。
 */
class AccountMaskerTest {

    @Test
    void maskLoginAccountKeepsFirstAndLastCharactersOrMasksShortValues() {
        assertThat(AccountMasker.maskLoginAccount("zhangsan")).isEqualTo("z***n");
        assertThat(AccountMasker.maskLoginAccount("abc")).isEqualTo("a***c");
        assertThat(AccountMasker.maskLoginAccount("ab")).isEqualTo("***");
        assertThat(AccountMasker.maskLoginAccount("a")).isEqualTo("***");
        assertThat(AccountMasker.maskLoginAccount("")).isEmpty();
        assertThat(AccountMasker.maskLoginAccount(null)).isEmpty();
    }

    @Test
    void maskRealNameKeepsSurnameAndReplacesRemainingCharacters() {
        assertThat(AccountMasker.maskRealName("张三")).isEqualTo("张*");
        assertThat(AccountMasker.maskRealName("上官婉儿")).isEqualTo("上***");
        assertThat(AccountMasker.maskRealName("李")).isEqualTo("李");
        assertThat(AccountMasker.maskRealName("")).isEmpty();
        assertThat(AccountMasker.maskRealName(null)).isEmpty();
    }
}
