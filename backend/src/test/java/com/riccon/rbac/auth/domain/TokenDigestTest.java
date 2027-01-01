package com.riccon.rbac.auth.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * 令牌与验证码 SHA-256 摘要领域工具单元测试。
 */
class TokenDigestTest {

    @Test
    void sha256HexMatchesKnownVectorAndAlwaysReturns64LowercaseHexCharacters() {
        assertThat(TokenDigest.sha256Hex("abc"))
                .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
        assertThat(TokenDigest.sha256Hex("")).hasSize(64).matches("[0-9a-f]{64}");
        assertThat(TokenDigest.sha256Hex("abc"))
                .isEqualTo(TokenDigest.sha256Hex("abc"))
                .isNotEqualTo(TokenDigest.sha256Hex("abd"));
    }
}
