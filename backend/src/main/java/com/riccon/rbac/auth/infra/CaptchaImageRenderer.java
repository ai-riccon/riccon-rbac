package com.riccon.rbac.auth.infra;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.Base64;

import javax.imageio.ImageIO;

import org.springframework.stereotype.Component;

import com.riccon.rbac.auth.domain.CaptchaImageGateway;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * 使用 JDK 内置 Java 2D 在 headless 模式渲染 PNG 图形验证码，不引入第三方验证码库。
 */
@Component
public class CaptchaImageRenderer implements CaptchaImageGateway {

    private static final int WIDTH = 132;
    private static final int HEIGHT = 44;
    private static final int FONT_SIZE = 26;
    private static final int NOISE_LINE_COUNT = 6;
    private static final int MAX_NOISE_OFFSET = 255;
    private static final int MIN_CHAR_OFFSET = 8;
    private static final int CHAR_STEP = 28;
    private final SecureRandom secureRandom = new SecureRandom();

    /**
     * 将验证码文本渲染为 PNG 并返回不带 data URI 前缀的 Base64 字符串。
     */
    public String render(String captchaCode) {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setColor(new Color(244, 246, 249));
            graphics.fillRect(0, 0, WIDTH, HEIGHT);
            drawNoise(graphics);
            graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, FONT_SIZE));
            for (int index = 0; index < captchaCode.length(); index++) {
                graphics.setColor(new Color(
                        secureRandom.nextInt(120),
                        secureRandom.nextInt(120),
                        secureRandom.nextInt(120)));
                int x = MIN_CHAR_OFFSET + index * CHAR_STEP;
                int y = HEIGHT - 10 + secureRandom.nextInt(6) - 3;
                graphics.drawString(String.valueOf(captchaCode.charAt(index)), x, y);
            }
        } finally {
            graphics.dispose();
        }
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", output);
            return Base64.getEncoder().encodeToString(output.toByteArray());
        } catch (IOException exception) {
            throw new BusinessException(
                    ApiErrorCode.COMMON_INTERNAL_ERROR, ApiErrorCode.COMMON_INTERNAL_ERROR.getMessage(), exception);
        }
    }

    private void drawNoise(Graphics2D graphics) {
        for (int index = 0; index < NOISE_LINE_COUNT; index++) {
            graphics.setColor(new Color(
                    secureRandom.nextInt(MAX_NOISE_OFFSET),
                    secureRandom.nextInt(MAX_NOISE_OFFSET),
                    secureRandom.nextInt(MAX_NOISE_OFFSET)));
            graphics.drawLine(
                    secureRandom.nextInt(WIDTH),
                    secureRandom.nextInt(HEIGHT),
                    secureRandom.nextInt(WIDTH),
                    secureRandom.nextInt(HEIGHT));
        }
    }
}
