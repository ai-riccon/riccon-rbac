package com.riccon.rbac.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.ConnectionCallback;
import org.yaml.snakeyaml.Yaml;

import com.riccon.rbac.platform.AbstractIntegrationTest.HttpResult;

import tools.jackson.databind.JsonNode;

/**
 * 审计日志不可篡改与保留集成测试：覆盖 AC-AUDIT-01-14 的修改删除接口不存在、数据库应用账号
 * UPDATE/DELETE 被拒绝且日志保持不变。
 */
abstract class AbstractAuditRetentionIT extends AbstractAuditExportFailureIT {

    private static final String API_DOC_REL = "docs/design/rbac/rbac-api-007-audit-revised.md";
    private static final String OPENAPI_REL = "docs/design/rbac/rbac-api-007-audit-revised.openapi.yaml";
    private static final String RESTRICTED_USER = "riccon_rbac_app";

    @Autowired
    private Environment environment;

    @Test
    @Tag("AC-AUDIT-01-14")
    void auditLogsHaveNoMutationEndpointsAndDbRejectsUpdateDelete() throws Exception {
        long operationLogId = 2900000000000000001L;
        long loginLogId = 3000000000000000001L;
        seedOperationLog(operationLogId, "2026-12-02T11:00:00", "admin", "10.0.0.4",
                2, 1, 1, "101", "张三", 1, "{\"realName\":\"张三\"}", "", "", "");
        seedLoginLog(loginLogId, "2026-12-02T09:00:00", "zhangsan", 4, "10.0.0.3", 1, "", 9L, "admin");
        String superadmin = loginAuditAdmin("superadmin", PERM_AUDIT_QUERY);

        assertNoMutationContract();
        String beforeOperation = jdbcTemplate.queryForObject(
                "SELECT CONCAT_WS('|', operator_account, source_ip, module_type, operation_type, target_type, "
                        + "target_id, target_name, result_status, change_before, change_after, extra_info, failure_reason) "
                        + "FROM audit_operation_log WHERE id = ?",
                String.class, operationLogId);
        String beforeLogin = jdbcTemplate.queryForObject(
                "SELECT CONCAT_WS('|', login_account, event_type, source_ip, result_status, failure_reason, "
                        + "operator_id, operator_account) FROM audit_login_log WHERE id = ?",
                String.class, loginLogId);
        int operationRowsBefore = countRows("audit_operation_log");
        int loginRowsBefore = countRows("audit_login_log");

        String password = "Aud-" + UUID.randomUUID().toString().replace("-", "");
        String url = jdbcTemplate.execute((ConnectionCallback<String>) connection -> connection.getMetaData().getURL());
        String rootPassword = environment.getProperty("spring.datasource.password");
        executeAsRoot(url, rootPassword,
                "DROP USER IF EXISTS '" + RESTRICTED_USER + "'@'%'",
                "CREATE USER '" + RESTRICTED_USER + "'@'%' IDENTIFIED BY '" + password + "'",
                "GRANT SELECT, INSERT ON riccon_rbac.audit_operation_log TO '" + RESTRICTED_USER + "'@'%'",
                "GRANT SELECT, INSERT ON riccon_rbac.audit_login_log TO '" + RESTRICTED_USER + "'@'%'");
        try (Connection restricted = DriverManager.getConnection(url, RESTRICTED_USER, password)) {
            assertUpdateDenied(restricted,
                    "UPDATE audit_operation_log SET result_status = 2 WHERE id = ?", operationLogId);
            assertUpdateDenied(restricted,
                    "DELETE FROM audit_operation_log WHERE id = ?", operationLogId);
            assertUpdateDenied(restricted,
                    "UPDATE audit_login_log SET result_status = 2 WHERE id = ?", loginLogId);
            assertUpdateDenied(restricted,
                    "DELETE FROM audit_login_log WHERE id = ?", loginLogId);
        } finally {
            executeAsRoot(url, rootPassword,
                    "REVOKE ALL PRIVILEGES, GRANT OPTION FROM '" + RESTRICTED_USER + "'@'%'",
                    "DROP USER IF EXISTS '" + RESTRICTED_USER + "'@'%'");
        }

        assertThat(countRows("audit_operation_log")).isEqualTo(operationRowsBefore);
        assertThat(countRows("audit_login_log")).isEqualTo(loginRowsBefore);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT CONCAT_WS('|', operator_account, source_ip, module_type, operation_type, target_type, "
                        + "target_id, target_name, result_status, change_before, change_after, extra_info, failure_reason) "
                        + "FROM audit_operation_log WHERE id = ?",
                String.class, operationLogId)).isEqualTo(beforeOperation);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT CONCAT_WS('|', login_account, event_type, source_ip, result_status, failure_reason, "
                        + "operator_id, operator_account) FROM audit_login_log WHERE id = ?",
                String.class, loginLogId)).isEqualTo(beforeLogin);

        HttpResult operationQuery = getOperationLogs(superadmin, "pageSize=200");
        HttpResult loginQuery = getLoginLogs(superadmin, "pageSize=200");
        assertThat(operationQuery.status()).as(operationQuery.rawBody()).isEqualTo(200);
        assertThat(operationQuery.body().path("code").asInt()).isZero();
        assertThat(containsLogId(operationQuery.body().path("data").path("list"), operationLogId)).isTrue();
        assertThat(loginQuery.status()).as(loginQuery.rawBody()).isEqualTo(200);
        assertThat(loginQuery.body().path("code").asInt()).isZero();
        assertThat(containsLogId(loginQuery.body().path("data").path("list"), loginLogId)).isTrue();
    }

    private void assertNoMutationContract() throws IOException {
        Path repoRoot = locateRepoRoot();
        String doc = Files.readString(repoRoot.resolve(API_DOC_REL), StandardCharsets.UTF_8);
        String yamlText = Files.readString(repoRoot.resolve(OPENAPI_REL), StandardCharsets.UTF_8);
        Map<String, Object> openApi = new Yaml().load(yamlText);
        @SuppressWarnings("unchecked")
        Map<String, Object> paths = (Map<String, Object>) openApi.get("paths");
        paths.forEach((path, methods) -> {
            if (path.startsWith("/v1/audit")) {
                @SuppressWarnings("unchecked")
                Map<String, Object> methodMap = (Map<String, Object>) methods;
                assertThat(methodMap.keySet()).as(path)
                        .allMatch(method -> "get".equals(method) || "post".equals(method));
            }
        });
        assertThat(doc).doesNotContain("PUT /v1/audit", "PATCH /v1/audit", "DELETE /v1/audit");
        assertThat(doc).contains(
                "GET /v1/audit/operation-logs", "GET /v1/audit/login-logs",
                "POST /v1/audit/operation-logs/export", "POST /v1/audit/login-logs/export");
    }

    private void executeAsRoot(String url, String rootPassword, String... sqls) throws SQLException {
        try (Connection root = DriverManager.getConnection(url, "root", rootPassword);
             Statement statement = root.createStatement()) {
            for (String sql : sqls) {
                statement.execute(sql);
            }
        }
    }

    private void assertUpdateDenied(Connection connection, String sql, long logId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, logId);
            assertThatThrownBy(statement::executeUpdate)
                    .isInstanceOf(SQLException.class)
                    .satisfies(error -> {
                        SQLException sqlException = (SQLException) error;
                        assertThat(sqlException.getErrorCode()).isEqualTo(1142);
                        assertThat(sqlException.getMessage()).contains("command denied");
                    });
        }
    }

    private int countRows(String table) {
        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
        return count == null ? 0 : count;
    }

    private boolean containsLogId(JsonNode list, long logId) {
        for (JsonNode node : list) {
            if (String.valueOf(logId).equals(node.path("logId").asText())) {
                return true;
            }
        }
        return false;
    }

    private Path locateRepoRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.exists(current.resolve(API_DOC_REL))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("无法定位仓库根目录");
    }
}
