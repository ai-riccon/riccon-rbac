package com.riccon.rbac.platform;

import java.io.IOException;
import java.net.ServerSocket;
import java.util.UUID;

import org.testcontainers.containers.FixedHostPortGenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.mysql.MySQLContainer;

/**
 * 集成测试共享的真实 MySQL 与 Redis Testcontainers 实例；Redis 使用固定宿主端口以支持重启恢复验证。
 */
final class TestContainers {

    private static final String MYSQL_TEST_USERNAME =
            "u" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
    private static final String MYSQL_TEST_PASSWORD = UUID.randomUUID().toString();

    static final MySQLContainer MYSQL = new MySQLContainer("mysql:8.4")
            .withDatabaseName("riccon_rbac")
            .withUsername(MYSQL_TEST_USERNAME)
            .withPassword(MYSQL_TEST_PASSWORD)
            .withCommand("--character-set-server=utf8mb4",
                    "--collation-server=utf8mb4_0900_as_cs",
                    "--default-time-zone=+08:00");

    static final int REDIS_FIXED_PORT = findFreePort();

    @SuppressWarnings("rawtypes")
    static final FixedHostPortGenericContainer REDIS = createRedisContainer();

    static {
        MYSQL.start();
        REDIS.start();
    }

    private TestContainers() {
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static FixedHostPortGenericContainer createRedisContainer() {
        FixedHostPortGenericContainer container = new FixedHostPortGenericContainer("redis:7.4-alpine");
        container.withFixedExposedPort(REDIS_FIXED_PORT, 6379);
        container.withCommand("redis-server", "--appendonly", "no");
        container.waitingFor(Wait.forLogMessage(".*Ready to accept connections.*", 1));
        return container;
    }

    static String mysqlJdbcUrl() {
        return MYSQL.getJdbcUrl();
    }

    static String mysqlUsername() {
        return MYSQL_TEST_USERNAME;
    }

    static String mysqlPassword() {
        return MYSQL_TEST_PASSWORD;
    }

    static String redisHost() {
        return REDIS.getHost();
    }

    static int redisPort() {
        return REDIS_FIXED_PORT;
    }

    private static int findFreePort() {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        } catch (IOException exception) {
            throw new IllegalStateException("无法分配 Redis 测试端口", exception);
        }
    }
}
