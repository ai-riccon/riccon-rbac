package com.riccon.rbac.platform;

import java.time.Instant;
import java.time.ZoneId;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import com.riccon.rbac.auth.domain.CaptchaCodeGenerator;

/**
 * 集成测试用可控时钟与固定验证码文本注入配置。
 */
@TestConfiguration
public class IntegrationTestConfiguration {

    public static final Instant BASE_INSTANT = Instant.parse("2027-01-01T02:00:00Z");
    public static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    public static final String FIXED_CAPTCHA_CODE = "AB12";

    @Bean
    @Primary
    public MutableClock mutableClock() {
        return new MutableClock(BASE_INSTANT, ZONE);
    }

    @Bean
    @Primary
    public CaptchaCodeGenerator testCaptchaCodeGenerator() {
        return () -> FIXED_CAPTCHA_CODE;
    }
}
