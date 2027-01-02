package com.riccon.rbac.audit;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.riccon.rbac.platform.AbstractIntegrationTest.HttpResult;

import tools.jackson.databind.JsonNode;

/**
 * 审计查询集成测试公共用例：覆盖 AC-AUDIT-01-09、10、11、17 的筛选、排序、分页、游标与脱敏。
 */
abstract class AbstractAuditQueryIT extends AbstractAuditWriteIT {

    @Test
    @Tag("AC-AUDIT-01-09")
    void operationLogsCombinedFiltersAndDescendingOrder() {
        seedOperationLog(2000000000000000001L, "2026-12-02T08:00:00", "admin", "10.0.0.4",
                2, 1, 1, "101", "张三", 1, "", "", "", "");
        seedOperationLog(2000000000000000002L, "2026-12-02T10:00:00", "admin", "10.0.0.4",
                3, 2, 2, "201", "运营角色", 1, "", "", "", "");
        seedOperationLog(2000000000000000003L, "2026-12-02T09:00:00", "operator9", "10.0.0.4",
                2, 1, 1, "102", "李四", 2, "", "", "", "参数错误");
        seedOperationLog(2000000000000000200L, "2026-12-02T11:00:00", "admin", "10.0.0.4",
                1, 2, 8, "", "安全策略", 1, "", "", "", "");
        seedOperationLog(2000000000000000100L, "2026-12-02T11:00:00", "admin", "10.0.0.4",
                1, 2, 8, "", "安全策略", 1, "", "", "", "");
        String admin = loginAuditAdmin("admin", PERM_AUDIT_QUERY);

        HttpResult combined = getOperationLogs(admin,
                "startTime=2026-12-02T00:00:00%2B08:00&endTime=2026-12-03T00:00:00%2B08:00"
                        + "&operatorAccount=admin&moduleType=USER&operationType=CREATE&resultStatus=SUCCESS"
                        + "&pageNum=1&pageSize=20");
        assertThat(combined.status()).as(combined.rawBody()).isEqualTo(200);
        assertThat(combined.body().path("data").path("total").asInt()).isEqualTo(1);
        assertThat(combined.body().path("data").path("list").get(0).path("logId").asText())
                .isEqualTo("2000000000000000001");

        HttpResult role = getOperationLogs(admin,
                "startTime=2026-12-02T00:00:00%2B08:00&endTime=2026-12-03T00:00:00%2B08:00"
                        + "&operatorAccount=admin&moduleType=ROLE&pageSize=20");
        assertThat(role.status()).isEqualTo(200);
        assertThat(role.body().path("data").path("total").asInt()).isEqualTo(1);
        assertThat(role.body().path("data").path("list").get(0).path("logId").asText())
                .isEqualTo("2000000000000000002");

        HttpResult all = getOperationLogs(admin, "pageSize=20");
        assertThat(all.status()).isEqualTo(200);
        JsonNode data = all.body().path("data");
        assertThat(data.path("total").asInt()).isEqualTo(5);
        JsonNode list = data.path("list");
        assertThat(list.size()).isEqualTo(5);
        assertThat(list.get(0).path("logId").asText()).isEqualTo("2000000000000000200");
        assertThat(list.get(1).path("logId").asText()).isEqualTo("2000000000000000100");
        assertThat(list.get(2).path("logId").asText()).isEqualTo("2000000000000000002");
        assertThat(list.get(3).path("logId").asText()).isEqualTo("2000000000000000003");
        assertThat(list.get(4).path("logId").asText()).isEqualTo("2000000000000000001");
        JsonNode first = list.get(0);
        assertThat(first.path("operatorId").asText()).isEqualTo("1");
        assertThat(first.path("operatorAccount").asText()).isEqualTo("a***n");
        assertThat(first.path("sourceIp").asText()).isEqualTo("10.0.0.4");
        assertThat(first.path("moduleType").asText()).isEqualTo("AUTH");
        assertThat(first.path("operationType").asText()).isEqualTo("UPDATE");
        assertThat(first.path("targetType").asText()).isEqualTo("SECURITY_POLICY");
        assertThat(first.path("targetId").asText()).isEmpty();
        assertThat(first.path("targetName").asText()).isEqualTo("安全策略");
        assertThat(first.path("resultStatus").asText()).isEqualTo("SUCCESS");
        assertThat(first.path("changeBefore").asText()).isEmpty();
        assertThat(first.path("changeAfter").asText()).isEmpty();
        assertThat(first.path("extraInfo").asText()).isEmpty();
        assertThat(first.path("failureReason").asText()).isEmpty();
        assertThat(list.get(4).path("targetName").asText()).isEqualTo("张*");
        assertThat(list.get(3).path("operatorAccount").asText()).isEqualTo("o***9");
        assertThat(list.get(3).path("failureReason").asText()).isEqualTo("参数错误");
    }

    @Test
    @Tag("AC-AUDIT-01-10")
    void loginLogsFilterByAccountFailureAndEventType() {
        seedFiveLoginLogs();
        String admin = loginAuditAdmin("admin", PERM_AUDIT_QUERY);

        HttpResult result = getLoginLogs(
                admin, "loginAccount=zhangsan&resultStatus=FAILURE&eventType=LOGIN_FAILURE&pageSize=20");

        assertThat(result.status()).as(result.rawBody()).isEqualTo(200);
        JsonNode data = result.body().path("data");
        assertThat(data.path("total").asInt()).isEqualTo(1);
        assertThat(data.path("list").size()).isEqualTo(1);
        JsonNode item = data.path("list").get(0);
        assertThat(item.path("eventType").asText()).isEqualTo("LOGIN_FAILURE");
        assertThat(item.path("resultStatus").asText()).isEqualTo("FAILURE");
        assertThat(item.path("loginAccount").asText()).isEqualTo("z***n");
        assertThat(item.path("sourceIp").asText()).isEqualTo("10.0.0.1");
        assertThat(item.path("operateTime").asText()).isEqualTo("2026-12-01T10:00:00+08:00");
    }

    @Test
    @Tag("AC-AUDIT-01-10")
    void loginLogsFilterByAccountAndEventLogout() {
        seedFiveLoginLogs();
        String admin = loginAuditAdmin("admin", PERM_AUDIT_QUERY);

        HttpResult result = getLoginLogs(admin, "loginAccount=lisi&eventType=LOGOUT&pageSize=20");

        assertThat(result.status()).isEqualTo(200);
        JsonNode data = result.body().path("data");
        assertThat(data.path("total").asInt()).isEqualTo(1);
        JsonNode item = data.path("list").get(0);
        assertThat(item.path("loginAccount").asText()).isEqualTo("l***i");
        assertThat(item.path("eventType").asText()).isEqualTo("LOGOUT");
        assertThat(item.path("resultStatus").asText()).isEqualTo("SUCCESS");
        assertThat(item.path("sourceIp").asText()).isEqualTo("10.0.0.2");
        assertThat(item.path("operateTime").asText()).isEqualTo("2026-12-02T09:00:00+08:00");
    }

    @Test
    @Tag("AC-AUDIT-01-10")
    void loginLogsFilterByOperateTimeRange() {
        seedFiveLoginLogs();
        String admin = loginAuditAdmin("admin", PERM_AUDIT_QUERY);

        HttpResult result = getLoginLogs(admin,
                "startTime=2026-12-02T00:00:00%2B08:00&endTime=2026-12-02T23:59:59%2B08:00&pageSize=20");

        assertThat(result.status()).isEqualTo(200);
        JsonNode data = result.body().path("data");
        assertThat(data.path("total").asInt()).isEqualTo(2);
        JsonNode list = data.path("list");
        assertThat(list.size()).isEqualTo(2);
        assertThat(list.get(0).path("operateTime").asText()).isEqualTo("2026-12-02T12:00:00+08:00");
        assertThat(list.get(1).path("operateTime").asText()).isEqualTo("2026-12-02T09:00:00+08:00");
    }

    @Test
    @Tag("AC-AUDIT-01-10")
    void loginLogsFilterBySourceIpReturnsTwo() {
        seedFiveLoginLogs();
        String admin = loginAuditAdmin("admin", PERM_AUDIT_QUERY);

        HttpResult result = getLoginLogs(admin, "sourceIp=10.0.0.2&pageSize=20");

        assertThat(result.status()).isEqualTo(200);
        JsonNode data = result.body().path("data");
        assertThat(data.path("total").asInt()).isEqualTo(2);
        JsonNode list = data.path("list");
        assertThat(list.size()).isEqualTo(2);
        assertThat(list.get(0).path("operateTime").asText()).isEqualTo("2026-12-03T08:00:00+08:00");
        assertThat(list.get(1).path("operateTime").asText()).isEqualTo("2026-12-02T09:00:00+08:00");
    }

    @Test
    @Tag("AC-AUDIT-01-10")
    void auditQueryForbiddenWithoutPermission() {
        long userId = seedEnabledUser("lisi", "李四", PWD_VALID_8);
        String token = loginToken("lisi", PWD_VALID_8);
        assertThat(userId).isPositive();

        HttpResult operationLogs = getOperationLogs(token, null);
        HttpResult loginLogs = getLoginLogs(token, null);

        assertError(operationLogs, 403, 100003, "无操作权限");
        assertError(loginLogs, 403, 100003, "无操作权限");
        assertThat(operationLogs.rawBody()).doesNotContain("logId", "list", "operatorAccount");
        assertThat(loginLogs.rawBody()).doesNotContain("logId", "list", "loginAccount");
    }

    @Test
    @Tag("AC-AUDIT-01-11")
    void auditPagination25RowsReturns10And5AcrossThreePages() {
        String admin = loginAuditAdmin("admin", PERM_AUDIT_QUERY);
        clearLoginLogs();
        for (int i = 0; i < 25; i++) {
            String time = String.format("2026-12-01T00:%02d:%02d", i, i);
            seedOperationLog(3000000000000000000L + i, time, "admin", "10.0.0.4",
                    2, 1, 1, String.valueOf(i), "用户" + i, 1, "", "", "", "");
            seedLoginLog(4000000000000000000L + i, time, "zhangsan", 1, "10.0.0.1", 1, "", 0, "");
        }

        List<String> operationIds = queryThreePages(admin, "/v1/audit/operation-logs", 25);
        List<String> loginIds = queryThreePages(admin, "/v1/audit/login-logs", 25);

        assertThat(operationIds).hasSize(25).doesNotHaveDuplicates();
        assertThat(loginIds).hasSize(25).doesNotHaveDuplicates();
        assertThat(operationIds.get(0)).isEqualTo("3000000000000000024");
        assertThat(operationIds.get(24)).isEqualTo("3000000000000000000");
        assertThat(loginIds.get(0)).isEqualTo("4000000000000000024");
        assertThat(loginIds.get(24)).isEqualTo("4000000000000000000");
    }

    @Test
    @Tag("AC-AUDIT-01-09")
    void auditQueryInvalidTimeRangeReturns170001() {
        String admin = loginAuditAdmin("admin", PERM_AUDIT_QUERY);

        HttpResult operation = getOperationLogs(admin,
                "startTime=2026-12-02T10:00:00%2B08:00&endTime=2026-12-02T10:00:00%2B08:00");
        HttpResult login = getLoginLogs(admin,
                "startTime=2026-12-03T00:00:00%2B08:00&endTime=2026-12-02T00:00:00%2B08:00");

        assertError(operation, 400, 170001, "时间范围不合法");
        assertError(login, 400, 170001, "时间范围不合法");
    }

    @Test
    @Tag("AC-AUDIT-01-11")
    void auditDeepPaginationAndCursorErrorsReturn170002() {
        String admin = loginAuditAdmin("admin", PERM_AUDIT_QUERY);
        for (int i = 0; i < 15; i++) {
            String time = String.format("2026-12-01T00:%02d:00", i);
            seedOperationLog(5000000000000000000L + i, time, "admin", "10.0.0.4",
                    2, 1, 1, String.valueOf(i), "用户" + i, 1, "", "", "", "");
        }

        HttpResult deepOffset = getOperationLogs(admin, "pageNum=52&pageSize=200");
        HttpResult invalidCursor = getOperationLogs(admin, "cursor=invalid-cursor&pageSize=20");
        assertError(deepOffset, 400, 170002, "分页参数不合法");
        assertError(invalidCursor, 400, 170002, "分页参数不合法");

        HttpResult first = getOperationLogs(admin, "pageNum=1&pageSize=10");
        assertThat(first.status()).as(first.rawBody()).isEqualTo(200);
        JsonNode firstData = first.body().path("data");
        assertThat(firstData.path("list").size()).isEqualTo(10);
        assertThat(firstData.path("nextCursor").isString()).isTrue();
        assertThat(firstData.path("nextCursor").asText()).isNotBlank();
        assertThat(firstData.path("totalCapped").isBoolean()).isTrue();
        String cursor = firstData.path("nextCursor").asText();

        HttpResult cursorWithPage = getOperationLogs(
                admin, "cursor=" + cursor + "&pageNum=2&pageSize=20");
        assertError(cursorWithPage, 400, 170002, "分页参数不合法");

        HttpResult second = getOperationLogs(admin, "cursor=" + cursor + "&pageSize=10");
        assertThat(second.status()).as(second.rawBody()).isEqualTo(200);
        JsonNode secondList = second.body().path("data").path("list");
        assertThat(secondList.size()).isEqualTo(5);
        Set<String> firstIds = idsOf(firstData.path("list"));
        Set<String> secondIds = idsOf(secondList);
        assertThat(firstIds).hasSize(10);
        assertThat(secondIds).hasSize(5);
        assertThat(firstIds).doesNotContainAnyElementsOf(secondIds);
        assertThat(second.body().path("data").path("total").asInt()).isEqualTo(15);
    }

    @Test
    @Tag("AC-AUDIT-01-17")
    void auditListsMaskAccountsForAdminWithoutSensitivePermission() {
        seedOperationLog(6000000000000000001L, "2026-12-02T08:00:00", "admin", "10.0.0.4",
                2, 1, 1, "101", "张三", 1,
                "{\"loginAccount\":\"zhangsan\",\"operatorAccount\":\"admin\",\"realName\":\"张三\"}",
                "{\"loginAccount\":\"zhangsan\",\"operatorAccount\":\"admin\",\"targetName\":\"张三\"}",
                "{\"operatorAccount\":\"admin\"}", "");
        seedOperationLog(6000000000000000002L, "2026-12-02T09:00:00", "zhangsan", "10.0.0.4",
                2, 2, 1, "102", "", 1, "", "", "", "");
        seedOperationLog(6000000000000000003L, "2026-12-02T10:00:00", "ab", "10.0.0.4",
                2, 2, 1, "103", "", 1, "", "", "", "");
        seedLoginLog(7000000000000000001L, "2026-12-02T08:00:00", "admin", 1, "10.0.0.1", 1, "", 0, "");
        seedLoginLog(7000000000000000002L, "2026-12-02T08:10:00", "zhangsan", 2, "10.0.0.1", 2, "密码错误", 0, "");
        seedLoginLog(7000000000000000003L, "2026-12-02T08:20:00", "ab", 3, "10.0.0.2", 1, "", 0, "");
        String normalAdmin = loginAuditAdmin("normaladmin", PERM_AUDIT_QUERY);

        HttpResult operationLogs = getOperationLogs(normalAdmin, "pageSize=200");
        assertThat(operationLogs.status()).as(operationLogs.rawBody()).isEqualTo(200);
        JsonNode opList = operationLogs.body().path("data").path("list");
        JsonNode adminRow = findOperationRow(opList, "6000000000000000001");
        assertThat(adminRow.path("operatorAccount").asText()).isEqualTo("a***n");
        assertThat(adminRow.path("targetName").asText()).isEqualTo("张*");
        assertThat(adminRow.path("changeBefore").asText())
                .contains("\"loginAccount\":\"z***n\"")
                .contains("\"operatorAccount\":\"a***n\"")
                .contains("\"realName\":\"张*\"");
        assertThat(adminRow.path("changeAfter").asText())
                .contains("\"loginAccount\":\"z***n\"")
                .contains("\"operatorAccount\":\"a***n\"")
                .contains("\"targetName\":\"张*\"");
        assertThat(adminRow.path("extraInfo").asText()).contains("\"operatorAccount\":\"a***n\"");
        assertThat(findOperationRow(opList, "6000000000000000002").path("operatorAccount").asText())
                .isEqualTo("z***n");
        assertThat(findOperationRow(opList, "6000000000000000003").path("operatorAccount").asText())
                .isEqualTo("***");
        assertThat(operationLogs.rawBody()).doesNotContain("\"zhangsan\"").doesNotContain("\"admin\"");

        HttpResult loginLogs = getLoginLogs(normalAdmin, "pageSize=200");
        assertThat(loginLogs.status()).as(loginLogs.rawBody()).isEqualTo(200);
        JsonNode loginList = loginLogs.body().path("data").path("list");
        assertThat(containsLoginAccount(loginList, "a***n")).isTrue();
        assertThat(containsLoginAccount(loginList, "z***n")).isTrue();
        assertThat(containsLoginAccount(loginList, "***")).isTrue();
        assertThat(loginLogs.rawBody()).doesNotContain("\"admin\"").doesNotContain("\"ab\"");
    }

    private void seedFiveLoginLogs() {
        seedLoginLog(1001L, "2026-12-01T10:00:00", "zhangsan", 2, "10.0.0.1", 2, "密码错误", 0, "");
        seedLoginLog(1002L, "2026-12-01T11:00:00", "zhangsan", 1, "10.0.0.1", 1, "", 0, "");
        seedLoginLog(1003L, "2026-12-02T09:00:00", "lisi", 3, "10.0.0.2", 1, "", 0, "");
        seedLoginLog(1004L, "2026-12-02T12:00:00", "zhangsan", 4, "10.0.0.3", 1, "", 9L, "admin");
        seedLoginLog(1005L, "2026-12-03T08:00:00", "lisi", 1, "10.0.0.2", 1, "", 0, "");
    }

    private List<String> queryThreePages(String token, String path, int expectedTotal) {
        List<String> allIds = new ArrayList<>();
        int[] expectedSizes = {10, 10, 5};
        for (int pageNum = 1; pageNum <= 3; pageNum++) {
            String query = "pageNum=" + pageNum + "&pageSize=10";
            HttpResult result = request("GET", path + "?" + query, null, token, null);
            assertThat(result.status()).as(result.rawBody()).isEqualTo(200);
            JsonNode data = result.body().path("data");
            assertThat(data.path("total").asInt()).isEqualTo(expectedTotal);
            JsonNode list = data.path("list");
            assertThat(list.size()).isEqualTo(expectedSizes[pageNum - 1]);
            for (JsonNode node : list) {
                allIds.add(node.path("logId").asText());
            }
        }
        return allIds;
    }

    private Set<String> idsOf(JsonNode list) {
        Set<String> ids = new HashSet<>();
        for (JsonNode node : list) {
            ids.add(node.path("logId").asText());
        }
        return ids;
    }

    private JsonNode findOperationRow(JsonNode list, String logId) {
        for (JsonNode node : list) {
            if (logId.equals(node.path("logId").asText())) {
                return node;
            }
        }
        throw new AssertionError("未找到 logId=" + logId);
    }

    private boolean containsLoginAccount(JsonNode list, String masked) {
        for (JsonNode node : list) {
            if (masked.equals(node.path("loginAccount").asText())) {
                return true;
            }
        }
        return false;
    }
}
