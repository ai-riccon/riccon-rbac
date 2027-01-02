package com.riccon.rbac.audit;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

import com.riccon.rbac.platform.AbstractIntegrationTest.HttpResult;

import tools.jackson.databind.JsonNode;

/**
 * 审计日志导出接口集成测试：覆盖 AC-AUDIT-01-12、AC-AUDIT-01-13 与 AC-AUDIT-01-14 的
 * CSV 导出成功、条件与完整账号保留、无权限失败审计、时间范围/请求体校验与 180 天保留可导出。
 */
abstract class AbstractAuditExportIT extends AbstractAuditCrossModuleIT {

    protected static final String PERM_AUDIT_EXPORT = "sys:audit:export";
    protected static final String OP_EXPORT_PATH = "/v1/audit/operation-logs/export";
    protected static final String LOGIN_EXPORT_PATH = "/v1/audit/login-logs/export";
    protected static final String OP_CSV_HEADER = "operateTime,operatorId,operatorAccount,sourceIp,moduleType,"
            + "operationType,targetType,targetId,targetName,resultStatus,changeBefore,changeAfter,extraInfo,failureReason";
    protected static final String LOGIN_CSV_HEADER = "operateTime,loginAccount,eventType,sourceIp,"
            + "resultStatus,failureReason,operatorId,operatorAccount";
    private static final HttpClient RAW_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5)).build();

    protected record RawResponse(int status, java.net.http.HttpHeaders headers, String body) {

        String header(String name) {
            return headers.firstValue(name).orElse(null);
        }
    }

    protected String loginExportAdmin(String account, String... extraPermissions) {
        String[] permissions = new String[extraPermissions.length + 2];
        permissions[0] = PERM_AUDIT_EXPORT;
        permissions[1] = PERM_AUDIT_QUERY;
        System.arraycopy(extraPermissions, 0, permissions, 2, extraPermissions.length);
        return loginAsAdmin(account, 1L, 1, false, permissions);
    }

    protected RawResponse postRaw(String path, Object body, String token) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl() + path))
                    .timeout(Duration.ofSeconds(30))
                    .header("Content-Type", "application/json")
                    .POST(body == null
                            ? HttpRequest.BodyPublishers.noBody()
                            : HttpRequest.BodyPublishers.ofString(
                                    objectMapper.writeValueAsString(body), StandardCharsets.UTF_8));
            if (token != null) {
                builder.header("Authorization", "Bearer " + token);
            }
            HttpResponse<String> response = RAW_CLIENT.send(
                    builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            String raw = response.body() == null ? "" : response.body();
            return new RawResponse(response.statusCode(), response.headers(), raw);
        } catch (IOException exception) {
            throw new IllegalStateException("HTTP 原始请求失败: " + path, exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("HTTP 原始请求被中断: " + path, exception);
        }
    }

    protected RawResponse exportOperationLogs(String token, Object body) {
        return postRaw(OP_EXPORT_PATH, body, token);
    }

    protected RawResponse exportLoginLogs(String token, Object body) {
        return postRaw(LOGIN_EXPORT_PATH, body, token);
    }

    protected void assertRawError(RawResponse response, int status, int code, String message) {
        assertThat(response.status()).as(response.body()).isEqualTo(status);
        JsonNode body = objectMapper.readTree(response.body());
        assertThat(body.path("code").asInt()).as(response.body()).isEqualTo(code);
        assertThat(body.path("message").asText()).isEqualTo(message);
        assertThat(body.path("data").isNull()).isTrue();
    }

    protected void assertNoCsvAttachment(RawResponse response) {
        assertThat(response.header("Content-Disposition")).isNull();
        String contentType = response.header("Content-Type");
        if (contentType != null) {
            assertThat(contentType.toLowerCase()).doesNotContain("text/csv");
        }
        assertThat(response.body()).doesNotContain(OP_CSV_HEADER).doesNotContain(LOGIN_CSV_HEADER);
    }

    protected Map<String, Object> rangeBody(String startTime, String endTime) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("startTime", startTime);
        body.put("endTime", endTime);
        return body;
    }

    @Test
    @Tag("AC-AUDIT-01-12")
    void exportOperationLogsCsvRetainsFullOperatorAndWritesAudit() {
        seedOperationLog(2100000000000000001L, "2026-12-02T08:00:00", "admin", "10.0.0.4",
                2, 1, 1, "101", "张三", 1, "", "", "", "");
        seedOperationLog(2100000000000000002L, "2026-12-02T09:00:00", "zhangsan", "10.0.0.5",
                2, 1, 1, "102", "李四", 1, "", "", "", "");
        seedOperationLog(2100000000000000003L, "2026-12-02T10:00:00", "admin", "10.0.0.4",
                3, 2, 2, "201", "运营角色", 1, "", "", "", "");
        seedOperationLog(2100000000000000004L, "2026-12-02T11:00:00", "admin", "10.0.0.4",
                2, 1, 1, "103", "王五", 2, "", "", "", "参数错误");
        String admin = loginExportAdmin("admin");

        RawResponse response = exportOperationLogs(
                admin, Map.of("moduleType", "USER", "resultStatus", "SUCCESS"));

        assertThat(response.status()).as(response.body()).isEqualTo(200);
        assertThat(response.header("Content-Type")).containsIgnoringCase("text/csv")
                .containsIgnoringCase("charset=utf-8");
        assertThat(response.header("Content-Disposition"))
                .isEqualTo("attachment; filename=\"operation-logs.csv\"");
        List<String> lines = response.body().lines().toList();
        assertThat(lines.get(0)).isEqualTo(OP_CSV_HEADER);
        assertThat(lines).hasSize(3);
        assertThat(response.body())
                .contains("2026-12-02T08:00:00+08:00")
                .contains("2026-12-02T09:00:00+08:00")
                .contains(",admin,")
                .contains("zhangsan")
                .contains("张三")
                .contains("李四")
                .doesNotContain("运营角色")
                .doesNotContain("王五")
                .doesNotContain("参数错误")
                .doesNotContain("a***n")
                .doesNotContainIgnoringCase("password")
                .doesNotContainIgnoringCase("captcha");

        HttpResult audits = getOperationLogs(admin, "operationType=EXPORT&resultStatus=SUCCESS&pageSize=20");
        assertThat(audits.status()).as(audits.rawBody()).isEqualTo(200);
        JsonNode auditData = audits.body().path("data");
        assertThat(auditData.path("total").asInt()).isEqualTo(1);
        JsonNode audit = auditData.path("list").get(0);
        assertThat(audit.path("moduleType").asText()).isEqualTo("AUDIT");
        assertThat(audit.path("operationType").asText()).isEqualTo("EXPORT");
        assertThat(audit.path("targetType").asText()).isEqualTo("AUDIT_LOG");
        assertThat(audit.path("resultStatus").asText()).isEqualTo("SUCCESS");
        assertThat(audit.path("operatorAccount").asText()).isEqualTo("a***n");
        assertThat(audit.path("extraInfo").asText())
                .contains("\"moduleType\":\"USER\"")
                .contains("\"resultStatus\":\"SUCCESS\"");
    }

    @Test
    @Tag("AC-AUDIT-01-12")
    void exportLoginLogsCsvRetainsFullAccountAndWritesAudit() {
        seedLoginLog(2200000000000000001L, "2026-12-01T10:00:00", "zhangsan", 1, "10.0.0.1", 1, "", 0, "");
        seedLoginLog(2200000000000000002L, "2026-12-01T11:00:00", "zhangsan", 2, "10.0.0.1", 2, "密码错误", 0, "");
        seedLoginLog(2200000000000000003L, "2026-12-01T12:00:00", "lisi", 1, "10.0.0.2", 1, "", 0, "");
        String admin = loginExportAdmin("admin");

        RawResponse response = exportLoginLogs(
                admin, Map.of("loginAccount", "zhangsan", "eventType", "LOGIN_SUCCESS"));

        assertThat(response.status()).as(response.body()).isEqualTo(200);
        assertThat(response.header("Content-Type")).containsIgnoringCase("text/csv")
                .containsIgnoringCase("charset=utf-8");
        assertThat(response.header("Content-Disposition"))
                .isEqualTo("attachment; filename=\"login-logs.csv\"");
        List<String> lines = response.body().lines().toList();
        assertThat(lines.get(0)).isEqualTo(LOGIN_CSV_HEADER);
        assertThat(lines).hasSize(2);
        assertThat(response.body())
                .contains("zhangsan")
                .contains("LOGIN_SUCCESS")
                .contains("2026-12-01T10:00:00+08:00")
                .doesNotContain("z***n")
                .doesNotContain("LOGIN_FAILURE")
                .doesNotContain("密码错误")
                .doesNotContain("lisi");

        HttpResult audits = getOperationLogs(admin, "operationType=EXPORT&resultStatus=SUCCESS&pageSize=20");
        assertThat(audits.status()).as(audits.rawBody()).isEqualTo(200);
        JsonNode auditData = audits.body().path("data");
        assertThat(auditData.path("total").asInt()).isEqualTo(1);
        JsonNode audit = auditData.path("list").get(0);
        assertThat(audit.path("operationType").asText()).isEqualTo("EXPORT");
        assertThat(audit.path("targetType").asText()).isEqualTo("AUDIT_LOG");
        assertThat(audit.path("resultStatus").asText()).isEqualTo("SUCCESS");
        assertThat(audit.path("extraInfo").asText())
                .contains("\"loginAccount\":\"z***n\"")
                .contains("\"eventType\":\"LOGIN_SUCCESS\"");
        String rawExtraInfo = jdbcTemplate.queryForObject(
                "SELECT extra_info FROM audit_operation_log WHERE operation_type = 13 AND result_status = 1 "
                        + "ORDER BY operate_time DESC, id DESC LIMIT 1",
                String.class);
        assertThat(rawExtraInfo)
                .contains("\"loginAccount\":\"zhangsan\"")
                .contains("\"eventType\":\"LOGIN_SUCCESS\"");
    }

    @Test
    @Tag("AC-AUDIT-01-13")
    void exportForbiddenWithoutPermissionWritesFailureAudit() {
        seedEnabledUser("lisi", "李四", PWD_VALID_8);
        String lisi = loginToken("lisi", PWD_VALID_8);
        String admin = loginExportAdmin("admin");

        RawResponse operation = exportOperationLogs(lisi, Map.of());
        RawResponse login = exportLoginLogs(lisi, Map.of());

        assertRawError(operation, 403, 100003, "无操作权限");
        assertRawError(login, 403, 100003, "无操作权限");
        assertNoCsvAttachment(operation);
        assertNoCsvAttachment(login);

        HttpResult audits = getOperationLogs(admin, "operationType=EXPORT&resultStatus=FAILURE&pageSize=20");
        assertThat(audits.status()).as(audits.rawBody()).isEqualTo(200);
        JsonNode auditData = audits.body().path("data");
        assertThat(auditData.path("total").asInt()).isEqualTo(2);
        JsonNode list = auditData.path("list");
        assertThat(Stream.of(list.get(0).path("targetName").asText(), list.get(1).path("targetName").asText()))
                .containsExactlyInAnyOrder("OPERATION_LOG", "LOGIN_LOG");
        for (JsonNode item : list) {
            assertThat(item.path("moduleType").asText()).isEqualTo("AUDIT");
            assertThat(item.path("operationType").asText()).isEqualTo("EXPORT");
            assertThat(item.path("targetType").asText()).isEqualTo("AUDIT_LOG");
            assertThat(item.path("resultStatus").asText()).isEqualTo("FAILURE");
            assertThat(item.path("failureReason").asText()).contains("无权限");
            assertThat(item.path("operatorAccount").asText()).isEqualTo("l***i");
            assertThat(item.path("operateTime").asText()).isNotBlank();
            assertThat(item.path("sourceIp").asText()).isNotBlank();
        }
    }

    @Test
    @Tag("AC-AUDIT-01-12")
    void auditExportInvalidTimeConditionsReturn170001() {
        String admin = loginExportAdmin("admin");

        RawResponse startOnly = exportOperationLogs(
                admin, Map.of("startTime", "2026-12-02T00:00:00+08:00"));
        RawResponse tooLong = exportOperationLogs(admin, rangeBody(
                "2025-01-01T00:00:00+08:00", "2026-12-31T23:59:59+08:00"));
        RawResponse endOnlyLogin = exportLoginLogs(
                admin, Map.of("endTime", "2026-12-02T00:00:00+08:00"));

        assertRawError(startOnly, 400, 170001, "时间范围不合法");
        assertRawError(tooLong, 400, 170001, "时间范围不合法");
        assertRawError(endOnlyLogin, 400, 170001, "时间范围不合法");
        assertNoCsvAttachment(startOnly);
        assertNoCsvAttachment(tooLong);
        assertNoCsvAttachment(endOnlyLogin);
    }

    @Test
    @Tag("AC-AUDIT-01-12")
    void auditExportMissingBodyRejected() {
        String admin = loginExportAdmin("admin");

        RawResponse operation = exportOperationLogs(admin, null);
        RawResponse login = exportLoginLogs(admin, null);

        assertRawError(operation, 400, 100001, "请求参数不合法");
        assertRawError(login, 400, 100001, "请求参数不合法");
        assertNoCsvAttachment(operation);
        assertNoCsvAttachment(login);
        HttpResult audits = getOperationLogs(admin, "operationType=EXPORT&resultStatus=SUCCESS&pageSize=20");
        assertThat(audits.status()).isEqualTo(200);
        assertThat(audits.body().path("data").path("total").asInt()).isZero();
    }

    @Test
    @Tag("AC-AUDIT-01-14")
    void logsAtExact180DaysStillQueryableAndExportable() {
        seedOperationLog(2300000000000000001L, "2026-07-05T10:00:00", "legacyadmin", "10.0.0.9",
                2, 1, 1, "301", "历史用户", 1, "", "", "", "");
        seedLoginLog(2400000000000000001L, "2026-07-05T10:00:00", "legacyuser", 1, "10.0.0.9", 1, "", 0, "");
        String admin = loginExportAdmin("admin");
        String start = "2026-07-05T00:00:00+08:00";
        String end = "2026-07-06T00:00:00+08:00";

        HttpResult operationQuery = getOperationLogs(admin,
                "startTime=2026-07-05T00:00:00%2B08:00&endTime=2026-07-06T00:00:00%2B08:00&pageSize=20");
        HttpResult loginQuery = getLoginLogs(admin,
                "startTime=2026-07-05T00:00:00%2B08:00&endTime=2026-07-06T00:00:00%2B08:00&pageSize=20");
        assertThat(operationQuery.status()).as(operationQuery.rawBody()).isEqualTo(200);
        assertThat(operationQuery.body().path("data").path("total").asInt()).isEqualTo(1);
        assertThat(operationQuery.body().path("data").path("list").get(0).path("logId").asText())
                .isEqualTo("2300000000000000001");
        assertThat(loginQuery.status()).as(loginQuery.rawBody()).isEqualTo(200);
        assertThat(loginQuery.body().path("data").path("total").asInt()).isEqualTo(1);
        assertThat(loginQuery.body().path("data").path("list").get(0).path("logId").asText())
                .isEqualTo("2400000000000000001");

        RawResponse operationExport = exportOperationLogs(admin, rangeBody(start, end));
        RawResponse loginExport = exportLoginLogs(admin, rangeBody(start, end));
        assertThat(operationExport.status()).as(operationExport.body()).isEqualTo(200);
        assertThat(loginExport.status()).as(loginExport.body()).isEqualTo(200);
        assertThat(operationExport.body())
                .contains("2026-07-05T10:00:00+08:00")
                .contains("legacyadmin")
                .contains("历史用户");
        assertThat(loginExport.body())
                .contains("2026-07-05T10:00:00+08:00")
                .contains("legacyuser");

        HttpResult operationAgain = getOperationLogs(admin,
                "startTime=2026-07-05T00:00:00%2B08:00&endTime=2026-07-06T00:00:00%2B08:00&pageSize=20");
        HttpResult loginAgain = getLoginLogs(admin,
                "startTime=2026-07-05T00:00:00%2B08:00&endTime=2026-07-06T00:00:00%2B08:00&pageSize=20");
        assertThat(operationAgain.body().path("data").path("total").asInt()).isEqualTo(1);
        assertThat(loginAgain.body().path("data").path("total").asInt()).isEqualTo(1);
    }

    @Test
    @Tag("AC-AUDIT-01-12")
    void exportCsvColumnsMatchOpenApiContract() throws IOException {
        Map<String, Object> openApi = new Yaml().load(Files.readString(
                locateRepoRoot().resolve("docs/design/rbac/rbac-api-007-audit-revised.openapi.yaml"),
                StandardCharsets.UTF_8));

        assertCsvContract(openApi, "/v1/audit/operation-logs/export", OP_CSV_HEADER);
        assertCsvContract(openApi, "/v1/audit/login-logs/export", LOGIN_CSV_HEADER);
    }

    @SuppressWarnings("unchecked")
    private void assertCsvContract(Map<String, Object> openApi, String path, String expectedHeader) {
        Map<String, Object> paths = (Map<String, Object>) openApi.get("paths");
        Map<String, Object> pathItem = (Map<String, Object>) paths.get(path);
        Map<String, Object> post = (Map<String, Object>) pathItem.get("post");
        Map<String, Object> responses = (Map<String, Object>) post.get("responses");
        Map<String, Object> ok = (Map<String, Object>) responses.get("200");
        Map<String, Object> content = (Map<String, Object>) ok.get("content");
        Map<String, Object> textCsv = (Map<String, Object>) content.get("text/csv");
        Map<String, Object> schema = (Map<String, Object>) textCsv.get("schema");
        String description = String.valueOf(schema.get("description"));
        String marker = "CSV 列顺序：";
        int index = description.indexOf(marker);
        assertThat(index).as(path + " OpenAPI CSV 列顺序说明存在").isGreaterThanOrEqualTo(0);
        String[] contractColumns = description.substring(index + marker.length()).trim().split(",");
        String[] headerColumns = expectedHeader.split(",");
        assertThat(headerColumns).as(path + " CSV 头列数").hasSameSizeAs(contractColumns);
        for (int column = 0; column < contractColumns.length; column++) {
            assertThat(headerColumns[column].trim())
                    .as(path + " 第 " + (column + 1) + " 列")
                    .isEqualTo(contractColumns[column].trim());
        }
    }

    private Path locateRepoRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.exists(current.resolve("docs/design/rbac/rbac-api-007-audit-revised.openapi.yaml"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("无法定位仓库根目录");
    }
}
