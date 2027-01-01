package com.riccon.rbac.user.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class UserFieldMaskerTest {

    @Test
    void masksLoginAccountAndRealName() {
        assertThat(UserFieldMasker.maskLoginAccount("zhangsan")).isEqualTo("z***n");
        assertThat(UserFieldMasker.maskLoginAccount("ab")).isEqualTo("***");
        assertThat(UserFieldMasker.maskLoginAccount("abc")).isEqualTo("a***c");
        assertThat(UserFieldMasker.maskLoginAccount("")).isEmpty();
        assertThat(UserFieldMasker.maskRealName("张三")).isEqualTo("张*");
        assertThat(UserFieldMasker.maskRealName("测试用户甲")).isEqualTo("测****");
        assertThat(UserFieldMasker.maskRealName("张")).isEqualTo("张");
        assertThat(UserFieldMasker.maskRealName(null)).isEmpty();
    }
}
