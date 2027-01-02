package com.riccon.rbac.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.riccon.rbac.config.param.AbstractParamIntegrationTest;
import com.riccon.rbac.config.param.ParamWriteMatrixSupport;

import tools.jackson.databind.JsonNode;

/**
 * 参数接口集成测试，覆盖 AC-CONFIG-02-01 至 AC-CONFIG-02-12 与 TC-CONFIG-02-001 至 TC-CONFIG-02-022。
 */
class ParamApiIT extends AbstractParamIntegrationTest {

    @Test
    @Tag("AC-CONFIG-02-01")
    void listParamsPagedAndFiltersByNameStatus() {
        String admin = loginWithPermissions("param_list_001", PERMISSION_PARAM_LIST);
        LocalDateTime base = nowLocal();
        long firstId = seedParam("sys.upload.limit", "上传限制", "10", 1, "上传限制备注", 0, base.minusMinutes(2));
        seedParam("sys.other", "其他参数", "20", 2, "其他备注", 0, base.minusMinutes(1));
        HttpResult all = listParams(admin, "pageNum=1&pageSize=20");
        assertThat(all.status()).isEqualTo(200);
        assertThat(all.body().path("code").asInt()).isZero();
        JsonNode data = all.body().path("data");
        assertThat(data.path("total").asInt()).isEqualTo(2);
        JsonNode list = data.path("list");
        assertThat(list.size()).isEqualTo(2);
        assertThat(list.get(0).path("paramCode").asText()).isEqualTo("sys.other");
        for (JsonNode item : list) {
            assertThat(item.has("paramId")).isTrue();
            assertThat(item.has("paramCode")).isTrue();
            assertThat(item.has("paramName")).isTrue();
            assertThat(item.has("paramValue")).isTrue();
            assertThat(item.has("enableStatus")).isTrue();
            assertThat(item.has("remark")).isTrue();
            assertThat(item.has("version")).isTrue();
        }
        HttpResult byName = listParams(admin, "paramName=" + encode("上传限制"));
        assertThat(byName.body().path("data").path("total").asInt()).isEqualTo(1);
        assertThat(byName.body().path("data").path("list").get(0).path("paramId").asText())
                .isEqualTo(String.valueOf(firstId));
        HttpResult disabled = listParams(admin, "enableStatus=DISABLED");
        assertThat(disabled.body().path("data").path("total").asInt()).isEqualTo(1);
        assertThat(disabled.body().path("data").path("list").get(0).path("paramCode").asText())
                .isEqualTo("sys.other");
    }

    @Test
    @Tag("AC-CONFIG-02-02")
    void createParamDefaultsEnabledAndAudits() {
        String admin = loginWithPermissions("param_create_002", PERMISSION_PARAM_CREATE, PERMISSION_PARAM_LIST);
        HttpResult created = createParam(admin, body(
                "paramCode", "sys.upload.limit", "paramName", "上传限制", "paramValue", "10"), "IDEM-PARAM-002");
        assertThat(created.status()).isEqualTo(200);
        assertThat(created.body().path("code").asInt()).isZero();
        String paramId = created.body().path("data").path("paramId").asText();
        assertThat(paramId).matches("^[1-9][0-9]*$");
        assertThat(created.body().path("data").path("version").asInt()).isZero();
        JsonNode detail = getParamDetail(admin, paramId).body().path("data");
        assertThat(detail.path("paramCode").asText()).isEqualTo("sys.upload.limit");
        assertThat(detail.path("paramName").asText()).isEqualTo("上传限制");
        assertThat(detail.path("paramValue").asText()).isEqualTo("10");
        assertThat(detail.path("enableStatus").asText()).isEqualTo("ENABLED");
        assertThat(detail.path("remark").asText()).isEmpty();
        assertThat(detail.path("version").asInt()).isZero();
        List<Map<String, Object>> logs = operationLogs(TARGET_PARAM, Long.parseLong(paramId), OP_CREATE);
        assertThat(logs).hasSize(1);
        assertThat(((Number) logs.get(0).get("module_type")).intValue()).isEqualTo(MODULE_CONFIG);
        assertThat(((Number) logs.get(0).get("operation_type")).intValue()).isEqualTo(OP_CREATE);
        assertThat(((Number) logs.get(0).get("target_type")).intValue()).isEqualTo(TARGET_PARAM);
        assertThat(((Number) logs.get(0).get("result_status")).intValue()).isEqualTo(RESULT_SUCCESS);
        assertThat(String.valueOf(logs.get(0).get("change_after"))).contains("sys.upload.limit", "上传限制", "10");
        assertThat(String.valueOf(logs.get(0).get("operator_account"))).isNotBlank();
        assertThat(String.valueOf(logs.get(0).get("source_ip"))).isNotBlank();
        assertThat(logs.get(0).get("operate_time")).isNotNull();
    }

    @Test
    @Tag("AC-CONFIG-02-03")
    void createParamDuplicateCodeRejected() {
        String admin = loginWithPermissions("param_dup_003", PERMISSION_PARAM_CREATE);
        seedParam("sys.upload.limit", "上传限制", "10", 1);
        int before = activeParamCount();
        HttpResult result = createParam(admin, body(
                "paramCode", "sys.upload.limit", "paramName", "重复编码参数", "paramValue", "20"), "IDEM-PARAM-003");
        assertApiError(result, 409, 160009, "参数编码已存在");
        assertThat(activeParamCount()).isEqualTo(before);
    }

    @Test
    @Tag("AC-CONFIG-02-03")
    void createParamBlankValueRejected() {
        String admin = loginWithPermissions("param_value_004", PERMISSION_PARAM_CREATE);
        HttpResult result = createParam(admin, body(
                "paramCode", "sys.blank.value", "paramName", "空值参数", "paramValue", ""), "IDEM-PARAM-004");
        assertApiError(result, 400, 160012, "参数值必填");
        assertThat(activeParamCount()).isZero();
    }

    @Test
    @Tag("AC-CONFIG-02-03")
    void createParamBlankNameRejected() {
        String admin = loginWithPermissions("param_name_005", PERMISSION_PARAM_CREATE);
        HttpResult result = createParam(admin, body(
                "paramCode", "sys.blank.name", "paramName", "   ", "paramValue", "10"), "IDEM-PARAM-005");
        assertApiError(result, 400, 160011, "参数名称必填");
        assertThat(activeParamCount()).isZero();
    }

    @Test
    @Tag("AC-CONFIG-02-03")
    void createParamInvalidStatusRejected() {
        String admin = loginWithPermissions("param_status_006", PERMISSION_PARAM_CREATE);
        HttpResult result = createParam(admin, body(
                "paramCode", "sys.invalid.status", "paramName", "非法状态参数", "paramValue", "10",
                "enableStatus", "PAUSED"), "IDEM-PARAM-006");
        assertApiError(result, 400, 160008, "状态取值非法");
        assertThat(activeParamCount()).isZero();
    }

    @Test
    @Tag("AC-CONFIG-02-03")
    void updateParamCodeImmutableRejected() {
        String admin = loginWithPermissions("param_immutable_007", PERMISSION_PARAM_UPDATE, PERMISSION_PARAM_LIST);
        long paramId = seedParam("sys.upload.limit", "上传限制", "10", 1, "原备注", 0, nowLocal());
        HttpResult result = updateParam(admin, String.valueOf(paramId), body(
                "paramCode", "sys.upload.limit.new", "paramName", "上传限制", "paramValue", "10",
                "remark", "原备注", "version", 0), "IDEM-PARAM-007");
        assertApiError(result, 400, 160010, "参数编码不可修改");
        JsonNode detail = getParamDetail(admin, String.valueOf(paramId)).body().path("data");
        assertThat(detail.path("paramCode").asText()).isEqualTo("sys.upload.limit");
        assertThat(detail.path("version").asInt()).isZero();
    }

    @Test
    @Tag("AC-CONFIG-02-04")
    void updateParamNameValueRemarkSucceedsWithAudit() {
        String admin = loginWithPermissions("param_update_008", PERMISSION_PARAM_UPDATE, PERMISSION_PARAM_LIST);
        long paramId = seedParam("sys.upload.limit", "上传限制", "10", 1, "旧备注", 0, nowLocal());
        HttpResult result = updateParam(admin, String.valueOf(paramId), body(
                "paramCode", "sys.upload.limit", "paramName", "上传大小限制", "paramValue", "20",
                "remark", "新备注", "version", 0), "IDEM-PARAM-008");
        assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().path("data").path("paramId").asText()).isEqualTo(String.valueOf(paramId));
        assertThat(result.body().path("data").path("version").asInt()).isEqualTo(1);
        JsonNode detail = getParamDetail(admin, String.valueOf(paramId)).body().path("data");
        assertThat(detail.path("paramName").asText()).isEqualTo("上传大小限制");
        assertThat(detail.path("paramValue").asText()).isEqualTo("20");
        assertThat(detail.path("remark").asText()).isEqualTo("新备注");
        List<Map<String, Object>> logs = operationLogs(TARGET_PARAM, paramId, OP_UPDATE);
        assertThat(logs).hasSize(1);
        assertThat(((Number) logs.get(0).get("result_status")).intValue()).isEqualTo(RESULT_SUCCESS);
        assertThat(String.valueOf(logs.get(0).get("change_before"))).contains("上传限制", "10", "旧备注");
        assertThat(String.valueOf(logs.get(0).get("change_after"))).contains("上传大小限制", "20", "新备注");
    }

    @Test
    @Tag("AC-CONFIG-02-05")
    void disableParamBlocksReadAndEnableRestoresValue() {
        String admin = loginWithPermissions("param_toggle_009", PERMISSION_PARAM_STATUS, PERMISSION_PARAM_READ);
        long paramId = seedParam("sys.upload.limit", "上传限制", "10", 1);
        HttpResult disabled = updateParamStatus(admin, String.valueOf(paramId), body(
                "enableStatus", "DISABLED", "version", 0), "IDEM-PARAM-009A");
        assertThat(disabled.status()).isEqualTo(200);
        assertThat(disabled.body().path("data").path("enableStatus").asText()).isEqualTo("DISABLED");
        assertThat(disabled.body().path("data").path("version").asInt()).isEqualTo(1);
        HttpResult blocked = getParamByCode(admin, "sys.upload.limit");
        assertApiError(blocked, 409, 160013, "参数已停用");
        HttpResult enabled = updateParamStatus(admin, String.valueOf(paramId), body(
                "enableStatus", "ENABLED", "version", 1), "IDEM-PARAM-009B");
        assertThat(enabled.status()).isEqualTo(200);
        assertThat(enabled.body().path("data").path("enableStatus").asText()).isEqualTo("ENABLED");
        assertThat(enabled.body().path("data").path("version").asInt()).isEqualTo(2);
        HttpResult read = getParamByCode(admin, "sys.upload.limit");
        assertThat(read.status()).isEqualTo(200);
        assertThat(read.body().path("data").path("paramValue").asText()).isEqualTo("10");
        List<Map<String, Object>> disableLogs = operationLogs(TARGET_PARAM, paramId, OP_DISABLE);
        assertThat(disableLogs).hasSize(1);
        assertThat(((Number) disableLogs.get(0).get("result_status")).intValue()).isEqualTo(RESULT_SUCCESS);
        assertThat(String.valueOf(disableLogs.get(0).get("change_before"))).contains("ENABLED");
        assertThat(String.valueOf(disableLogs.get(0).get("change_after"))).contains("DISABLED");
        List<Map<String, Object>> enableLogs = operationLogs(TARGET_PARAM, paramId, OP_ENABLE);
        assertThat(enableLogs).hasSize(1);
        assertThat(((Number) enableLogs.get(0).get("result_status")).intValue()).isEqualTo(RESULT_SUCCESS);
        assertThat(String.valueOf(enableLogs.get(0).get("change_before"))).contains("DISABLED");
        assertThat(String.valueOf(enableLogs.get(0).get("change_after"))).contains("ENABLED");
    }

    @Test
    @Tag("AC-CONFIG-02-06")
    void getEnabledParamByCodeReturnsValue() {
        String reader = loginWithPermissions("param_reader_010", PERMISSION_PARAM_READ);
        seedParam("sys.upload.limit", "上传限制", "10", 1);
        HttpResult result = getParamByCode(reader, "sys.upload.limit");
        assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().path("code").asInt()).isZero();
        JsonNode data = result.body().path("data");
        assertThat(data.path("paramCode").asText()).isEqualTo("sys.upload.limit");
        assertThat(data.path("paramName").asText()).isEqualTo("上传限制");
        assertThat(data.path("paramValue").asText()).isEqualTo("10");
    }

    @Test
    @Tag("AC-CONFIG-02-07")
    void getParamByCodeUnknownReturnsNotFound() {
        String reader = loginWithPermissions("param_unknown_011", PERMISSION_PARAM_READ);
        HttpResult result = getParamByCode(reader, "sys.unknown");
        assertApiError(result, 404, 100004, "资源不存在");
    }

    @Test
    @Tag("AC-CONFIG-02-08")
    void deleteParamSucceedsAndReadReturnsNotFound() {
        String admin = loginWithPermissions("param_delete_012", PERMISSION_PARAM_DELETE, PERMISSION_PARAM_LIST,
                PERMISSION_PARAM_READ);
        long paramId = seedParam("sys.upload.limit", "上传限制", "10", 1);
        HttpResult deleted = deleteParam(admin, String.valueOf(paramId), 0, "IDEM-PARAM-012");
        assertThat(deleted.status()).isEqualTo(200);
        assertThat(deleted.body().path("code").asInt()).isZero();
        assertThat(deleted.body().path("message").asText()).isEqualTo("success");
        assertThat(deleted.body().path("data").isNull()).isTrue();
        JsonNode list = listParams(admin, "pageSize=200").body().path("data").path("list");
        assertThat(list.size()).isZero();
        HttpResult read = getParamByCode(admin, "sys.upload.limit");
        assertApiError(read, 404, 100004, "资源不存在");
        List<Map<String, Object>> logs = operationLogs(TARGET_PARAM, paramId, OP_DELETE);
        assertThat(logs).hasSize(1);
        assertThat(((Number) logs.get(0).get("module_type")).intValue()).isEqualTo(MODULE_CONFIG);
        assertThat(((Number) logs.get(0).get("result_status")).intValue()).isEqualTo(RESULT_SUCCESS);
        assertThat(String.valueOf(logs.get(0).get("change_before"))).contains("sys.upload.limit", "上传限制");
        Map<String, Object> row = paramRow(paramId);
        assertThat(((Number) row.get("is_deleted")).intValue()).isEqualTo(1);
        assertThat(((Number) row.get("delete_token")).longValue()).isEqualTo(paramId);
    }

    @Test
    @Tag("AC-CONFIG-02-09")
    void paramCreateAndDeleteForbiddenWithoutPermission() {
        long paramId = seedParam("sys.upload.limit", "上传限制", "10", 1);
        String lisi = loginWithoutPermissions("lisi_param_013");
        HttpResult create = createParam(lisi, body(
                "paramCode", "sys.forbidden.013", "paramName", "越权参数", "paramValue", "10"), "IDEM-PARAM-013A");
        assertApiError(create, 403, 100003, "无操作权限");
        HttpResult delete = deleteParam(lisi, String.valueOf(paramId), 0, "IDEM-PARAM-013B");
        assertApiError(delete, 403, 100003, "无操作权限");
        assertThat(activeParamCount()).isEqualTo(1);
        Map<String, Object> row = paramRow(paramId);
        assertThat(String.valueOf(row.get("param_code"))).isEqualTo("sys.upload.limit");
        assertThat(String.valueOf(row.get("param_name"))).isEqualTo("上传限制");
        assertThat(String.valueOf(row.get("param_value"))).isEqualTo("10");
        assertThat(((Number) row.get("version")).intValue()).isZero();
        assertThat(((Number) row.get("is_deleted")).intValue()).isZero();
    }

    @Test
    @Tag("AC-CONFIG-02-10")
    void filterParamByCodeAndDetailReturnsFields() {
        String admin = loginWithPermissions("param_filter_014", PERMISSION_PARAM_LIST);
        long paramId = seedParam("sys.upload.limit", "上传限制", "10", 1, "上传备注", 0, nowLocal());
        seedParam("sys.other", "其他参数", "20", 1);
        HttpResult byCode = listParams(admin, "paramCode=sys.upload.limit");
        assertThat(byCode.status()).isEqualTo(200);
        assertThat(byCode.body().path("data").path("total").asInt()).isEqualTo(1);
        assertThat(byCode.body().path("data").path("list").get(0).path("paramCode").asText())
                .isEqualTo("sys.upload.limit");
        HttpResult none = listParams(admin, "paramCode=not_exist_param");
        assertThat(none.status()).isEqualTo(200);
        assertThat(none.body().path("data").path("total").asInt()).isZero();
        assertThat(none.body().path("data").path("list").size()).isZero();
        HttpResult detailResult = getParamDetail(admin, String.valueOf(paramId));
        assertThat(detailResult.status()).isEqualTo(200);
        assertThat(detailResult.body().path("data").path("paramCode").asText()).isEqualTo("sys.upload.limit");
        assertThat(detailResult.body().path("data").path("paramName").asText()).isEqualTo("上传限制");
        assertThat(detailResult.body().path("data").path("paramValue").asText()).isEqualTo("10");
        assertThat(detailResult.body().path("data").path("enableStatus").asText()).isEqualTo("ENABLED");
        assertThat(detailResult.body().path("data").path("remark").asText()).isEqualTo("上传备注");
        assertThat(detailResult.body().path("data").path("version").asInt()).isZero();
    }

    @Test
    @Tag("AC-CONFIG-02-11")
    void paramWritesAndFailureWriteAuditRecords() {
        String admin = loginWithPermissions("param_audit_015", PERMISSION_PARAM_STATUS, PERMISSION_PARAM_CREATE,
                PERMISSION_AUDIT_QUERY);
        long paramId = seedParam("sys.upload.limit", "上传限制", "10", 1);
        HttpResult disabled = updateParamStatus(admin, String.valueOf(paramId), body(
                "enableStatus", "DISABLED", "version", 0), "IDEM-PARAM-015A");
        assertThat(disabled.status()).isEqualTo(200);
        assertThat(disabled.body().path("data").path("enableStatus").asText()).isEqualTo("DISABLED");
        HttpResult duplicate = createParam(admin, body(
                "paramCode", "sys.upload.limit", "paramName", "重复参数", "paramValue", "10"), "IDEM-PARAM-015B");
        assertApiError(duplicate, 409, 160009, "参数编码已存在");
        HttpResult logsResult = getOperationLogs(admin, "moduleType=CONFIG&pageSize=200");
        assertThat(logsResult.status()).isEqualTo(200);
        JsonNode list = logsResult.body().path("data").path("list");
        JsonNode success = findAudit(list, "PARAM", String.valueOf(paramId), "DISABLE", "SUCCESS");
        assertThat(success).isNotNull();
        assertThat(success.path("moduleType").asText()).isEqualTo("CONFIG");
        assertThat(success.path("operatorAccount").asText()).isNotBlank();
        assertThat(success.path("operateTime").asText()).isNotBlank();
        assertThat(success.path("sourceIp").asText()).isNotBlank();
        assertThat(success.path("changeBefore").asText()).contains("ENABLED");
        assertThat(success.path("changeAfter").asText()).contains("DISABLED");
        JsonNode failure = findAudit(list, "PARAM", null, "CREATE", "FAILURE");
        assertThat(failure).isNotNull();
        assertThat(failure.path("moduleType").asText()).isEqualTo("CONFIG");
        assertThat(failure.path("failureReason").asText()).isEqualTo("参数编码已存在");
        assertThat(failure.path("operatorAccount").asText()).isNotBlank();
        assertThat(failure.path("operateTime").asText()).isNotBlank();
        assertThat(failure.path("sourceIp").asText()).isNotBlank();
    }

    @Test
    @Tag("AC-CONFIG-02-12")
    void paramReadPermissionControlsByCodeAccess() {
        seedParam("sys.upload.limit", "上传限制", "10", 1);
        String reader = loginWithPermissions("param_read_ok_016", PERMISSION_PARAM_READ);
        HttpResult allowed = getParamByCode(reader, "sys.upload.limit");
        assertThat(allowed.status()).isEqualTo(200);
        assertThat(allowed.body().path("data").path("paramValue").asText()).isEqualTo("10");
        String noreader = loginWithoutPermissions("param_read_no_016");
        HttpResult denied = getParamByCode(noreader, "sys.upload.limit");
        assertApiError(denied, 403, 100003, "无操作权限");
        assertThat(denied.rawBody()).doesNotContain("\"paramValue\"");
    }

    @Test
    @Tag("AC-CONFIG-02-02")
    void createParamSameKeyReplayReturnsFirstResult() {
        String admin = loginWithPermissions("param_replay_017", PERMISSION_PARAM_CREATE);
        Map<String, Object> request = body(
                "paramCode", "sys.replay.017", "paramName", "重放参数", "paramValue", "10");
        HttpResult first = createParam(admin, request, "IDEM-PARAM-017");
        assertThat(first.status()).isEqualTo(200);
        String paramId = first.body().path("data").path("paramId").asText();
        assertThat(first.body().path("data").path("version").asInt()).isZero();
        HttpResult replay = createParam(admin, request, "IDEM-PARAM-017");
        assertThat(replay.status()).isEqualTo(200);
        assertThat(replay.body().path("code").asInt()).isZero();
        assertThat(replay.body().path("data").path("paramId").asText()).isEqualTo(paramId);
        assertThat(replay.body().path("data").path("version").asInt()).isZero();
        assertThat(idempotentReplayHeader(replay)).isEqualTo("true");
        assertThat(activeParamCountByCode("sys.replay.017")).isEqualTo(1);
        assertThat(successAuditCount(TARGET_PARAM, Long.parseLong(paramId), OP_CREATE)).isEqualTo(1);
    }

    @Test
    @Tag("AC-CONFIG-02-02")
    void createParamSameKeyDifferentPayloadConflict() {
        String admin = loginWithPermissions("param_conflict_018", PERMISSION_PARAM_CREATE);
        HttpResult first = createParam(admin, body(
                "paramCode", "sys.replay.018", "paramName", "幂等参数", "paramValue", "10"), "IDEM-PARAM-018");
        assertThat(first.status()).isEqualTo(200);
        HttpResult conflict = createParam(admin, body(
                "paramCode", "sys.replay.018", "paramName", "幂等参数", "paramValue", "99"), "IDEM-PARAM-018");
        assertApiError(conflict, 409, 100006, "幂等键对应的请求参数不一致");
        assertThat(idempotentReplayHeader(conflict)).isNotEqualTo("true");
        assertThat(activeParamCountByCode("sys.replay.018")).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT param_value FROM config_param WHERE param_code = ? AND is_deleted = 0",
                String.class, "sys.replay.018")).isEqualTo("10");
    }

    @Test
    @Tag("AC-CONFIG-02-02")
    void createParamCrossUserSameKeyConflict() {
        String admin1 = loginWithPermissions("param_cross_019a", PERMISSION_PARAM_CREATE);
        String admin2 = loginWithPermissions("param_cross_019b", PERMISSION_PARAM_CREATE);
        HttpResult first = createParam(admin1, body(
                "paramCode", "sys.replay.019", "paramName", "跨用户参数", "paramValue", "10"), "IDEM-PARAM-019");
        assertThat(first.status()).isEqualTo(200);
        HttpResult conflict = createParam(admin2, body(
                "paramCode", "sys.replay.019b", "paramName", "跨用户参数B", "paramValue", "10"), "IDEM-PARAM-019");
        assertApiError(conflict, 409, 100006, "幂等键对应的请求参数不一致");
        assertThat(idempotentReplayHeader(conflict)).isNotEqualTo("true");
        assertThat(activeParamCountByCode("sys.replay.019")).isEqualTo(1);
        assertThat(activeParamCountByCode("sys.replay.019b")).isZero();
    }

    @Test
    @Tag("AC-CONFIG-02-04")
    void paramWriteStaleVersionConflict() {
        String admin = loginWithPermissions("param_stale_020", PERMISSION_PARAM_UPDATE, PERMISSION_PARAM_STATUS,
                PERMISSION_PARAM_DELETE, PERMISSION_PARAM_LIST);
        long paramId = seedParam("sys.upload.limit", "上传限制", "10", 1, "原备注", 3, nowLocal());
        HttpResult update = updateParam(admin, String.valueOf(paramId), body(
                "paramName", "新名称", "paramValue", "20", "remark", "新备注", "version", 2), "IDEM-PARAM-020A");
        assertApiError(update, 409, 100005, "资源状态冲突");
        HttpResult status = updateParamStatus(admin, String.valueOf(paramId), body(
                "enableStatus", "DISABLED", "version", 2), "IDEM-PARAM-020B");
        assertApiError(status, 409, 100005, "资源状态冲突");
        HttpResult delete = deleteParam(admin, String.valueOf(paramId), 2, "IDEM-PARAM-020C");
        assertApiError(delete, 409, 100005, "资源状态冲突");
        JsonNode detail = getParamDetail(admin, String.valueOf(paramId)).body().path("data");
        assertThat(detail.path("paramName").asText()).isEqualTo("上传限制");
        assertThat(detail.path("paramValue").asText()).isEqualTo("10");
        assertThat(detail.path("remark").asText()).isEqualTo("原备注");
        assertThat(detail.path("enableStatus").asText()).isEqualTo("ENABLED");
        assertThat(detail.path("version").asInt()).isEqualTo(3);
    }

    @Test
    @Tag("AC-CONFIG-02-02")
    void createParamMissingIdempotencyKeyRejected() {
        String admin = loginWithPermissions("param_nokey_021", PERMISSION_PARAM_CREATE);
        HttpResult result = createParam(admin, body(
                "paramCode", "sys.noheader.021", "paramName", "无幂等键参数", "paramValue", "10"), null);
        assertApiError(result, 400, 100001, "请求参数不合法");
        assertThat(activeParamCountByCode("sys.noheader.021")).isZero();
    }

    @Test
    @Tag("AC-CONFIG-02-09")
    void paramEndpointsRequireAuthentication() {
        assertApiError(listParams(null, null), 401, 100002, "未认证或凭证已过期");
        assertApiError(getParamDetail(null, "1"), 401, 100002, "未认证或凭证已过期");
        assertApiError(createParam(null, body(
                "paramCode", "sys.noauth.024", "paramName", "未认证参数", "paramValue", "10"),
                "IDEM-PARAM-401A"), 401, 100002, "未认证或凭证已过期");
        assertApiError(updateParam(null, "1", body(
                "paramName", "未认证", "paramValue", "10", "version", 0), "IDEM-PARAM-401B"),
                401, 100002, "未认证或凭证已过期");
        assertApiError(updateParamStatus(null, "1", body(
                "enableStatus", "DISABLED", "version", 0), "IDEM-PARAM-401C"),
                401, 100002, "未认证或凭证已过期");
        assertApiError(deleteParam(null, "1", 0, "IDEM-PARAM-401D"), 401, 100002, "未认证或凭证已过期");
        assertApiError(getParamByCode(null, "sys.upload.limit"), 401, 100002, "未认证或凭证已过期");
    }

    @Test
    @Tag("AC-CONFIG-02-09")
    void paramManagementEndpointsRequirePermission() {
        seedParam("sys.upload.limit", "上传限制", "10", 1);
        String readerOnly = loginWithPermissions("param_forbid_024", PERMISSION_PARAM_READ);
        assertApiError(listParams(readerOnly, null), 403, 100003, "无操作权限");
        assertApiError(getParamDetail(readerOnly, "1"), 403, 100003, "无操作权限");
        assertApiError(updateParam(readerOnly, "1", body(
                "paramName", "越权修改", "paramValue", "10", "version", 0), "IDEM-PARAM-403A"),
                403, 100003, "无操作权限");
        assertApiError(updateParamStatus(readerOnly, "1", body(
                "enableStatus", "DISABLED", "version", 0), "IDEM-PARAM-403B"),
                403, 100003, "无操作权限");
    }

    @Test
    @Tag("AC-CONFIG-02-02")
    void paramWriteEndpointsIdempotencyMatrix() {
        String admin1 = loginWithPermissions("param_matrix_022a", PERMISSION_PARAM_CREATE, PERMISSION_PARAM_UPDATE,
                PERMISSION_PARAM_STATUS, PERMISSION_PARAM_DELETE);
        String admin2 = loginWithPermissions("param_matrix_022b", PERMISSION_PARAM_CREATE, PERMISSION_PARAM_UPDATE,
                PERMISSION_PARAM_STATUS, PERMISSION_PARAM_DELETE);
        ParamWriteMatrixSupport.assertCreateMatrix(this, admin1, admin2);
        ParamWriteMatrixSupport.assertUpdateMatrix(this, admin1, admin2);
        ParamWriteMatrixSupport.assertStatusMatrix(this, admin1, admin2);
        ParamWriteMatrixSupport.assertDeleteMatrix(this, admin1, admin2);
    }
}
