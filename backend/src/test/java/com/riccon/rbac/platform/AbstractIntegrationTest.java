package com.riccon.rbac.platform;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.DockerClientFactory;

import com.github.dockerjava.api.DockerClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.riccon.rbac.RbacApplication;

/**
 * 后端集成测试基类：启动真实 MySQL/Redis Testcontainers、Flyway 基线与随机端口服务。
 */
@SpringBootTest(
        classes = {RbacApplication.class, IntegrationTestConfiguration.class},
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class AbstractIntegrationTest {

    protected static final ZoneId ZONE_ID = IntegrationTestConfiguration.ZONE;
    protected static final String FIXED_CAPTCHA_CODE = IntegrationTestConfiguration.FIXED_CAPTCHA_CODE;
    protected static final String WRONG_CAPTCHA_CODE = "ZZ99";
    private static final String TEST_HMAC_SECRET = "test-hmac-" + UUID.randomUUID();
    private static final String[] TABLES_TO_CLEAN = {
        "audit_login_log",
        "audit_operation_log",
        "auth_session",
        "auth_credential",
        "auth_security_policy",
        "user_role",
        "user_account",
        "role_menu",
        "role_data_scope_dept",
        "role_info",
        "menu_node",
        "dept_node",
        "config_dict_item",
        "config_dict_type",
        "config_param",
        "user_init_marker",
        "platform_idempotency_record"
    };
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private static final DockerClient DOCKER_CLIENT = DockerClientFactory.instance().client();

    @LocalServerPort
    protected int serverPort;

    @Autowired
    protected MutableClock clock;

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @Autowired
    protected StringRedisTemplate redisTemplate;

    @Autowired
    protected PasswordEncoder passwordEncoder;

    @Autowired
    protected ObjectMapper objectMapper;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", TestContainers::mysqlJdbcUrl);
        registry.add("spring.datasource.username", TestContainers::mysqlUsername);
        registry.add("spring.datasource.password", TestContainers::mysqlPassword);
        registry.add("spring.data.redis.host", TestContainers::redisHost);
        registry.add("spring.data.redis.port", TestContainers::redisPort);
        registry.add("spring.flyway.enabled", () -> "true");
        registry.add("spring.flyway.locations", () -> "classpath:db/migration");
        registry.add("spring.main.banner-mode", () -> "off");
        registry.add("riccon.platform.idempotency-hmac-secret", () -> TEST_HMAC_SECRET);
        registry.add("riccon.platform.captcha-generate-limit-per-minute", () -> "30");
        registry.add("riccon.platform.captcha-max-concurrent-generations", () -> "20");
    }

    @BeforeEach
    void resetState() {
        clock.setInstant(IntegrationTestConfiguration.BASE_INSTANT);
        cleanDatabase();
        flushRedis();
        jdbcTemplate.update(
                "INSERT INTO dept_node (id, parent_id, dept_name, display_order, is_root) VALUES (1, 0, '根部门', 1, 1)");
    }

    protected void cleanDatabase() {
        for (String table : TABLES_TO_CLEAN) {
            jdbcTemplate.update("DELETE FROM " + table);
        }
    }

    protected void flushRedis() {
        redisTemplate.execute((RedisCallback<Void>) connection -> {
            connection.serverCommands().flushAll();
            return null;
        });
    }

    protected LocalDateTime nowLocal() {
        return LocalDateTime.ofInstant(clock.instant(), ZONE_ID);
    }

    protected long seedUser(String loginAccount, String realName, int enableStatus, String rawPassword) {
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO user_account (login_account, real_name, dept_id, enable_status, is_initial_admin) "
                            + "VALUES (?, ?, 1, ?, 0)",
                    Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, loginAccount);
            statement.setString(2, realName);
            statement.setInt(3, enableStatus);
            return statement;
        }, keyHolder);
        long userId = keyHolder.getKey().longValue();
        String passwordHash = passwordEncoder.encode(rawPassword);
        jdbcTemplate.update(
                "INSERT INTO auth_credential (user_id, password_hash, password_changed_time, failed_attempt_count, "
                        + "is_password_change_required) VALUES (?, ?, ?, 0, 0)",
                userId, passwordHash, nowLocal());
        return userId;
    }

    protected long seedEnabledUser(String loginAccount, String realName, String rawPassword) {
        return seedUser(loginAccount, realName, 1, rawPassword);
    }

    protected String newTestPassword() {
        return "Tst-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12) + "9a";
    }

    protected JsonNode issueCaptchaData() {
        HttpResult result = postJson("/v1/auth/captcha", null, null, null);
        if (result.status() != 200 || result.body().path("code").asInt() != 0) {
            throw new IllegalStateException("验证码获取失败: " + result.body());
        }
        return result.body().path("data");
    }

    protected HttpResult login(String loginAccount, String password, String captchaId, String captchaCode) {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("loginAccount", loginAccount);
        request.put("password", password);
        if (captchaId != null) {
            request.put("captchaId", captchaId);
        }
        if (captchaCode != null) {
            request.put("captchaCode", captchaCode);
        }
        return postJson("/v1/auth/login", request, null, null);
    }

    protected HttpResult postJson(String path, Object body, String token, String traceId) {
        try {
            String json = body == null ? "" : objectMapper.writeValueAsString(body);
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl() + path))
                    .timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "application/json")
                    .POST(body == null
                            ? HttpRequest.BodyPublishers.noBody()
                            : HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8));
            applyHeaders(builder, token, traceId);
            HttpResponse<String> response = HTTP_CLIENT.send(
                    builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            return toHttpResult(response);
        } catch (IOException exception) {
            throw new IllegalStateException("HTTP POST 请求失败: " + path, exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("HTTP POST 请求被中断: " + path, exception);
        }
    }

    protected HttpResult getJson(String path, String token, String traceId) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl() + path))
                    .timeout(Duration.ofSeconds(15))
                    .GET();
            applyHeaders(builder, token, traceId);
            HttpResponse<String> response = HTTP_CLIENT.send(
                    builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            return toHttpResult(response);
        } catch (IOException exception) {
            throw new IllegalStateException("HTTP GET 请求失败: " + path, exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("HTTP GET 请求被中断: " + path, exception);
        }
    }

    private void applyHeaders(HttpRequest.Builder builder, String token, String traceId) {
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        if (traceId != null) {
            builder.header("X-Trace-Id", traceId);
        }
    }

    private HttpResult toHttpResult(HttpResponse<String> response) throws IOException {
        String rawBody = response.body() == null ? "" : response.body();
        JsonNode body = rawBody.isBlank() ? objectMapper.nullNode() : objectMapper.readTree(rawBody);
        return new HttpResult(response.statusCode(), body, response.headers().map(), rawBody);
    }

    protected String baseUrl() {
        return "http://127.0.0.1:" + serverPort;
    }

    protected String header(HttpResult result, String name) {
        return result.headers().entrySet().stream()
                .filter(entry -> entry.getKey().equalsIgnoreCase(name))
                .map(entry -> entry.getValue().get(0))
                .findFirst()
                .orElse(null);
    }

    protected void stopRedisContainer() {
        DOCKER_CLIENT.stopContainerCmd(TestContainers.REDIS.getContainerId()).exec();
        waitUntilPortClosed(TestContainers.redisHost(), TestContainers.redisPort(), Duration.ofSeconds(10));
    }

    protected void startRedisContainer() {
        DOCKER_CLIENT.startContainerCmd(TestContainers.REDIS.getContainerId()).exec();
        waitUntilPortOpen(TestContainers.redisHost(), TestContainers.redisPort(), Duration.ofSeconds(30));
        waitUntilRedisResponds(Duration.ofSeconds(30));
    }

    private void waitUntilPortClosed(String host, int port, Duration timeout) {
        Instant deadline = Instant.now().plus(timeout);
        while (Instant.now().isBefore(deadline)) {
            if (!isPortOpen(host, port)) {
                return;
            }
            sleepQuietly();
        }
        throw new IllegalStateException("Redis 端口在超时时间内未关闭");
    }

    private void waitUntilPortOpen(String host, int port, Duration timeout) {
        Instant deadline = Instant.now().plus(timeout);
        while (Instant.now().isBefore(deadline)) {
            if (isPortOpen(host, port)) {
                return;
            }
            sleepQuietly();
        }
        throw new IllegalStateException("Redis 端口在超时时间内未启动");
    }

    private void waitUntilRedisResponds(Duration timeout) {
        Instant deadline = Instant.now().plus(timeout);
        while (Instant.now().isBefore(deadline)) {
            try {
                redisTemplate.hasKey("riccon:test:ping");
                return;
            } catch (RuntimeException exception) {
                sleepQuietly();
            }
        }
        throw new IllegalStateException("Redis 在重启后未恢复响应", new IllegalStateException("timeout"));
    }

    private boolean isPortOpen(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 300);
            return true;
        } catch (IOException exception) {
            return false;
        }
    }

    private void sleepQuietly() {
        try {
            Thread.sleep(100);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("等待 Redis 状态时被中断", exception);
        }
    }

    public record HttpResult(
            int status, JsonNode body, Map<String, java.util.List<String>> headers, String rawBody) {
    }
}
