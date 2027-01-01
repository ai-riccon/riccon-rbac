package com.riccon.rbac.auth.domain;

import java.util.Optional;

/**
 * 图形验证码 Redis 存储网关接口，由基础设施层实现。
 */
public interface CaptchaStore {

    /**
     * 保存验证码摘要记录并按有效秒数设置 TTL。
     */
    void save(String captchaId, CaptchaChallenge challenge, int ttlSeconds);

    /**
     * 原子读取并删除验证码记录，不存在返回空。
     */
    Optional<CaptchaChallenge> consume(String captchaId);
}
