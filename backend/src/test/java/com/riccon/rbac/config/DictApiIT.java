package com.riccon.rbac.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.riccon.rbac.config.dict.AbstractDictIntegrationTest;
import com.riccon.rbac.config.dict.DictWriteMatrixSupport;

import tools.jackson.databind.JsonNode;

/**
 * 字典接口集成测试，覆盖 AC-CONFIG-01-01 至 AC-CONFIG-01-16 与 TC-CONFIG-01-001 至 023、025 至 031。
 */
class DictApiIT extends AbstractDictIntegrationTest {
    @Test
    @Tag("AC-CONFIG-01-01")
    void listDictTypesPagedAndFiltersByNameStatus() {
        String admin = loginWithPermissions("dict_list_001", PERMISSION_LIST); long statusType = seedDictType("user_status", "用户状态", 1, "状态备注", 0, nowLocal());
        seedDictType("dict_gender", "性别", 2, "", 0, nowLocal()); HttpResult all = getDictTypes(admin, "pageNum=1&pageSize=20");
        assertThat(all.status()).isEqualTo(200); assertThat(all.body().path("code").asInt()).isZero();
        assertThat(all.body().path("data").path("total").asInt()).isEqualTo(2); JsonNode list = all.body().path("data").path("list");
        assertThat(list.size()).isEqualTo(2);
        for (JsonNode item : list) {
            assertThat(item.has("dictTypeId")).isTrue(); assertThat(item.has("dictCode")).isTrue();
            assertThat(item.has("dictName")).isTrue(); assertThat(item.has("enableStatus")).isTrue();
            assertThat(item.has("remark")).isTrue(); assertThat(item.has("version")).isTrue();
        }
        HttpResult byName = getDictTypes(admin, "dictName=" + DictWriteMatrixSupport.encode("用户状态"));
        assertThat(byName.body().path("data").path("total").asInt()).isEqualTo(1);
        assertThat(byName.body().path("data").path("list").get(0).path("dictTypeId").asText())
                .isEqualTo(String.valueOf(statusType)); HttpResult disabled = getDictTypes(admin, "enableStatus=DISABLED");
        assertThat(disabled.body().path("data").path("total").asInt()).isEqualTo(1);
        assertThat(disabled.body().path("data").path("list").get(0).path("dictCode").asText())
                .isEqualTo("dict_gender");
    }
    @Test
    @Tag("AC-CONFIG-01-02")
    void createDictTypeDefaultsEnabledAndAudits() {
        String admin = loginWithPermissions("dict_create_002", PERMISSION_CREATE, PERMISSION_LIST);
        Map<String, Object> request = body("dictCode", "user_status", "dictName", "用户状态");
        HttpResult created = createDictType(admin, request, "IDEM-CONFIG-002"); assertThat(created.status()).isEqualTo(200);
        assertThat(created.body().path("code").asInt()).isZero();
        String dictTypeId = created.body().path("data").path("dictTypeId").asText(); assertThat(dictTypeId).matches("^[1-9][0-9]*$");
        assertThat(created.body().path("data").path("version").asInt()).isZero(); JsonNode detail = getDictTypeDetail(admin, dictTypeId).body().path("data");
        assertThat(detail.path("dictCode").asText()).isEqualTo("user_status"); assertThat(detail.path("dictName").asText()).isEqualTo("用户状态");
        assertThat(detail.path("enableStatus").asText()).isEqualTo("ENABLED"); assertThat(detail.path("remark").asText()).isEmpty();
        assertThat(detail.path("version").asInt()).isZero(); List<Map<String, Object>> logs = operationLogs(TARGET_DICT_TYPE, Long.parseLong(dictTypeId), OP_CREATE);
        assertThat(logs).hasSize(1); assertThat(((Number) logs.get(0).get("module_type")).intValue()).isEqualTo(MODULE_CONFIG);
        assertThat(((Number) logs.get(0).get("result_status")).intValue()).isEqualTo(RESULT_SUCCESS);
        assertThat(String.valueOf(logs.get(0).get("change_after"))).contains("user_status", "用户状态");
        assertThat(String.valueOf(logs.get(0).get("operator_account"))).isNotBlank();
        assertThat(String.valueOf(logs.get(0).get("source_ip"))).isNotBlank(); assertThat(logs.get(0).get("operate_time")).isNotNull();
    }
    @Test
    @Tag("AC-CONFIG-01-03")
    void createDictTypeDuplicateCodeRejected() {
        String admin = loginWithPermissions("dict_dup_003", PERMISSION_CREATE); seedDictType("user_status", "用户状态", 1); int before = activeDictTypeCount();
        HttpResult result = createDictType(admin, body("dictCode", "user_status", "dictName", "重复类型"),
                "IDEM-CONFIG-003"); assertApiError(result, 409, 160001, "字典类型编码已存在"); assertThat(activeDictTypeCount()).isEqualTo(before);
    }
    @Test
    @Tag("AC-CONFIG-01-03")
    void createDictTypeBlankNameRejected() {
        String admin = loginWithPermissions("dict_name_004", PERMISSION_CREATE); int before = activeDictTypeCount();
        HttpResult result = createDictType(admin, body("dictCode", "blank_name_type", "dictName", "  ",
                "enableStatus", "ENABLED"), "IDEM-CONFIG-004"); assertApiError(result, 400, 160014, "名称必填"); assertThat(activeDictTypeCount()).isEqualTo(before);
    }
    @Test
    @Tag("AC-CONFIG-01-03")
    void createDictTypeInvalidStatusRejected() {
        String admin = loginWithPermissions("dict_status_005", PERMISSION_CREATE);
        HttpResult result = createDictType(admin, body("dictCode", "invalid_status_type", "dictName", "非法状态类型",
                "enableStatus", "PAUSED"), "IDEM-CONFIG-005"); assertApiError(result, 400, 160008, "状态取值非法"); assertThat(activeDictTypeCount()).isZero();
    }
    @Test
    @Tag("AC-CONFIG-01-03")
    void updateDictTypeCodeImmutableRejected() {
        String admin = loginWithPermissions("dict_immutable_006", PERMISSION_UPDATE, PERMISSION_LIST);
        long typeId = seedDictType("user_status", "用户状态", 1, "原备注", 0, nowLocal());
        HttpResult result = updateDictType(admin, String.valueOf(typeId), body(
                "dictCode", "user_status_new", "dictName", "用户状态", "enableStatus", "ENABLED",
                "remark", "原备注", "version", 0), "IDEM-CONFIG-006"); assertApiError(result, 400, 160002, "字典类型编码不可修改");
        JsonNode detail = getDictTypeDetail(admin, String.valueOf(typeId)).body().path("data");
        assertThat(detail.path("dictCode").asText()).isEqualTo("user_status"); assertThat(detail.path("version").asInt()).isZero();
    }
    @Test
    @Tag("AC-CONFIG-01-04")
    void createDictItemsDefaultEnabledAndSorted() {
        String admin = loginWithPermissions("dict_item_create_007", PERMISSION_CREATE, PERMISSION_LIST); long typeId = seedDictType("user_status", "用户状态", 1);
        HttpResult first = createDictItem(admin, String.valueOf(typeId), body(
                "itemLabel", "启用", "itemValue", "1", "displayOrder", 1), "IDEM-CONFIG-007A");
        HttpResult second = createDictItem(admin, String.valueOf(typeId), body(
                "itemLabel", "停用", "itemValue", "0", "displayOrder", 2), "IDEM-CONFIG-007B"); assertThat(first.status()).isEqualTo(200);
        assertThat(second.status()).isEqualTo(200); assertThat(first.body().path("data").path("dictItemId").asText()).matches("^[1-9][0-9]*$");
        assertThat(first.body().path("data").path("version").asInt()).isZero(); assertThat(second.body().path("data").path("version").asInt()).isZero();
        HttpResult listed = listDictItems(admin, String.valueOf(typeId), null); assertThat(listed.status()).isEqualTo(200);
        JsonNode data = listed.body().path("data"); assertThat(data.path("total").asInt()).isEqualTo(2);
        assertThat(data.path("list").get(0).path("itemValue").asText()).isEqualTo("1"); assertThat(data.path("list").get(1).path("itemValue").asText()).isEqualTo("0");
        assertThat(data.path("list").get(0).path("enableStatus").asText()).isEqualTo("ENABLED");
        assertThat(data.path("list").get(1).path("enableStatus").asText()).isEqualTo("ENABLED");
        List<Map<String, Object>> logs = allModuleOperationLogs().stream()
                .filter(row -> ((Number) row.get("target_type")).intValue() == TARGET_DICT_ITEM)
                .filter(row -> ((Number) row.get("operation_type")).intValue() == OP_CREATE)
                .filter(row -> ((Number) row.get("result_status")).intValue() == RESULT_SUCCESS)
                .toList(); assertThat(logs).hasSize(2);
    }
    @Test
    @Tag("AC-CONFIG-01-05")
    void createDictItemDuplicateValueRejected() {
        String admin = loginWithPermissions("dict_item_dup_008", PERMISSION_CREATE); long typeId = seedDictType("user_status", "用户状态", 1);
        seedDictItem(typeId, "1", "启用", 1, 1);
        HttpResult result = createDictItem(admin, String.valueOf(typeId), body(
                "itemLabel", "重复启用", "itemValue", "1", "displayOrder", 3), "IDEM-CONFIG-008");
        assertApiError(result, 409, 160003, "字典项值已存在"); assertThat(activeDictItemCount(typeId)).isEqualTo(1);
    }
    @Test
    @Tag("AC-CONFIG-01-05")
    void createDictItemBlankValueRejected() {
        String admin = loginWithPermissions("dict_item_value_009", PERMISSION_CREATE); long typeId = seedDictType("user_status", "用户状态", 1);
        HttpResult result = createDictItem(admin, String.valueOf(typeId), body(
                "itemLabel", "空值项", "itemValue", " ", "displayOrder", 3), "IDEM-CONFIG-009"); assertApiError(result, 400, 160004, "字典项值必填");
        assertThat(activeDictItemCount(typeId)).isZero();
    }
    @Test
    @Tag("AC-CONFIG-01-05")
    void createDictItemBlankLabelRejected() {
        String admin = loginWithPermissions("dict_item_label_010", PERMISSION_CREATE); long typeId = seedDictType("user_status", "用户状态", 1);
        HttpResult result = createDictItem(admin, String.valueOf(typeId), body(
                "itemLabel", "", "itemValue", "9", "displayOrder", 3), "IDEM-CONFIG-010"); assertApiError(result, 400, 160005, "标签必填");
        assertThat(activeDictItemCount(typeId)).isZero();
    }
    @Test
    @Tag("AC-CONFIG-01-05")
    void createDictItemZeroDisplayOrderRejected() {
        String admin = loginWithPermissions("dict_item_order_011", PERMISSION_CREATE); long typeId = seedDictType("user_status", "用户状态", 1);
        HttpResult result = createDictItem(admin, String.valueOf(typeId), body(
                "itemLabel", "零顺序项", "itemValue", "8", "displayOrder", 0), "IDEM-CONFIG-011");
        assertApiError(result, 400, 160006, "显示顺序必须为正整数"); assertThat(activeDictItemCount(typeId)).isZero();
    }
    @Test
    @Tag("AC-CONFIG-01-06")
    void updateDictItemLabelOrderSucceedsWithAudit() {
        String admin = loginWithPermissions("dict_item_update_012", PERMISSION_UPDATE, PERMISSION_LIST);
        long typeId = seedDictType("user_status", "用户状态", 1); long itemId = seedDictItem(typeId, "1", "启用", 1, 1);
        HttpResult result = updateDictItem(admin, String.valueOf(itemId), body(
                "itemValue", "1", "itemLabel", "已启用", "displayOrder", 5,
                "enableStatus", "ENABLED", "version", 0), "IDEM-CONFIG-012"); assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().path("data").path("dictItemId").asText()).isEqualTo(String.valueOf(itemId));
        assertThat(result.body().path("data").path("version").asInt()).isEqualTo(1);
        JsonNode item = listDictItems(admin, String.valueOf(typeId), null).body().path("data").path("list").get(0);
        assertThat(item.path("itemLabel").asText()).isEqualTo("已启用"); assertThat(item.path("displayOrder").asInt()).isEqualTo(5);
        List<Map<String, Object>> logs = operationLogs(TARGET_DICT_ITEM, itemId, OP_UPDATE); assertThat(logs).hasSize(1);
        assertThat(((Number) logs.get(0).get("result_status")).intValue()).isEqualTo(RESULT_SUCCESS);
        assertThat(String.valueOf(logs.get(0).get("change_before"))).contains("启用", "\"displayOrder\":1");
        assertThat(String.valueOf(logs.get(0).get("change_after"))).contains("已启用", "\"displayOrder\":5");
    }
    @Test
    @Tag("AC-CONFIG-01-06")
    void deleteDictItemSucceedsAndAuditsBeforeValue() {
        String admin = loginWithPermissions("dict_item_delete_013", PERMISSION_DELETE, PERMISSION_LIST); long typeId = seedDictType("user_status", "用户状态", 1);
        long itemId = seedDictItem(typeId, "0", "停用", 2, 1); HttpResult result = deleteDictItem(admin, String.valueOf(itemId), 0, "IDEM-CONFIG-013");
        assertThat(result.status()).isEqualTo(200); assertThat(result.body().path("code").asInt()).isZero();
        assertThat(result.body().path("message").asText()).isEqualTo("success"); assertThat(result.body().path("data").isNull()).isTrue();
        assertThat(activeDictItemCount(typeId)).isZero(); List<Map<String, Object>> logs = operationLogs(TARGET_DICT_ITEM, itemId, OP_DELETE);
        assertThat(logs).hasSize(1); assertThat(((Number) logs.get(0).get("result_status")).intValue()).isEqualTo(RESULT_SUCCESS);
        assertThat(String.valueOf(logs.get(0).get("change_before"))).contains("0", "停用");
    }
    @Test
    @Tag("AC-CONFIG-01-07")
    void getEnabledDictItemsReturnsEnabledSortedOnly() {
        String reader = loginWithPermissions("dict_reader_014", PERMISSION_READ); long typeId = seedDictType("user_status", "用户状态", 1);
        seedDictItem(typeId, "2", "草稿", 2, 1); seedDictItem(typeId, "1", "启用", 1, 1);
        seedDictItem(typeId, "0", "停用", 3, 2); HttpResult result = getEnabledDictItems(reader, "user_status", "pageNum=1&pageSize=20");
        assertThat(result.status()).isEqualTo(200); JsonNode data = result.body().path("data");
        assertThat(data.path("total").asInt()).isEqualTo(2); assertThat(data.path("list").size()).isEqualTo(2);
        assertThat(data.path("list").get(0).path("itemValue").asText()).isEqualTo("1"); assertThat(data.path("list").get(0).path("itemLabel").asText()).isEqualTo("启用");
        assertThat(data.path("list").get(0).path("displayOrder").asInt()).isEqualTo(1); assertThat(data.path("list").get(1).path("itemValue").asText()).isEqualTo("2");
        assertThat(data.toString()).doesNotContain("\"0\"");
    }
    @Test
    @Tag("AC-CONFIG-01-08")
    void disabledDictTypeReturnsEmptyThenReenableFiltersDisabledItem() {
        String admin = loginWithPermissions("dict_toggle_015", PERMISSION_UPDATE, PERMISSION_READ, PERMISSION_LIST); long typeId = seedDictType("user_status", "用户状态", 1);
        long enabledItemId = seedDictItem(typeId, "1", "启用", 1, 1); long disabledItemId = seedDictItem(typeId, "0", "停用", 2, 1);
        HttpResult disabled = updateDictType(admin, String.valueOf(typeId), body(
                "dictCode", "user_status", "dictName", "用户状态", "enableStatus", "DISABLED",
                "remark", "", "version", 0), "IDEM-CONFIG-015A");
        assertThat(disabled.status()).isEqualTo(200);
        assertThat(disabled.body().path("data").path("version").asInt()).isEqualTo(1);
        HttpResult whenDisabled = getEnabledDictItems(admin, "user_status", null);
        assertThat(whenDisabled.body().path("data").path("total").asInt()).isZero();
        assertThat(whenDisabled.body().path("data").path("list").size()).isZero();
        HttpResult enabled = updateDictType(admin, String.valueOf(typeId), body(
                "dictCode", "user_status", "dictName", "用户状态", "enableStatus", "ENABLED",
                "remark", "", "version", 1), "IDEM-CONFIG-015B");
        assertThat(enabled.status()).isEqualTo(200);
        assertThat(enabled.body().path("data").path("version").asInt()).isEqualTo(2);
        assertThat(getDictTypeDetail(admin, String.valueOf(typeId)).body().path("data").path("enableStatus").asText())
                .isEqualTo("ENABLED");
        HttpResult disableItem = updateDictItem(admin, String.valueOf(disabledItemId), body(
                "itemValue", "0", "itemLabel", "停用", "displayOrder", 2,
                "enableStatus", "DISABLED", "version", 0), "IDEM-CONFIG-015C");
        assertThat(disableItem.status()).isEqualTo(200);
        HttpResult after = getEnabledDictItems(admin, "user_status", null);
        assertThat(after.body().path("data").path("total").asInt()).isEqualTo(1);
        assertThat(after.body().path("data").path("list").get(0).path("itemValue").asText()).isEqualTo("1");
        assertThat(after.body().path("data").path("list").toString()).doesNotContain("\"0\"");
        assertThat(enabledItemId).isPositive();
    }
    @Test
    @Tag("AC-CONFIG-01-09")
    void getEnabledDictItemsUnknownCodeReturnsEmpty() {
        String reader = loginWithPermissions("dict_unknown_016", PERMISSION_READ);
        HttpResult result = getEnabledDictItems(reader, "unknown_type", null);
        assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().path("code").asInt()).isZero();
        assertThat(result.body().path("data").path("total").asInt()).isZero();
        assertThat(result.body().path("data").path("list").isArray()).isTrue();
        assertThat(result.body().path("data").path("list").size()).isZero();
    }
    @Test
    @Tag("AC-CONFIG-01-10")
    void deleteDictTypeWithItemsRejected() {
        String admin = loginWithPermissions("dict_del_has_017", PERMISSION_DELETE, PERMISSION_LIST);
        long typeId = seedDictType("user_status", "用户状态", 1);
        seedDictItem(typeId, "1", "启用", 1, 1);
        HttpResult result = deleteDictType(admin, String.valueOf(typeId), 0, "IDEM-CONFIG-017");
        assertApiError(result, 409, 160007, "存在字典项，不可删除");
        JsonNode detail = getDictTypeDetail(admin, String.valueOf(typeId)).body().path("data");
        assertThat(detail.path("dictCode").asText()).isEqualTo("user_status");
        assertThat(detail.path("version").asInt()).isZero();
    }
    @Test
    @Tag("AC-CONFIG-01-11")
    void deleteEmptyDictTypeSucceedsAndAudits() {
        String admin = loginWithPermissions("dict_del_empty_018", PERMISSION_DELETE, PERMISSION_LIST);
        long typeId = seedDictType("empty_type", "空类型", 1);
        HttpResult result = deleteDictType(admin, String.valueOf(typeId), 0, "IDEM-CONFIG-018");
        assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().path("message").asText()).isEqualTo("success");
        assertThat(result.body().path("data").isNull()).isTrue();
        HttpResult listed = getDictTypes(admin, "pageSize=200");
        assertThat(listed.body().path("data").path("list").toString()).doesNotContain("empty_type");
        List<Map<String, Object>> logs = operationLogs(TARGET_DICT_TYPE, typeId, OP_DELETE);
        assertThat(logs).hasSize(1);
        assertThat(((Number) logs.get(0).get("result_status")).intValue()).isEqualTo(RESULT_SUCCESS);
    }
    @Test
    @Tag("AC-CONFIG-01-12")
    void deleteDictTypeForbiddenWithoutPermission() {
        String lisi = loginWithoutPermissions("lisi");
        long typeId = seedDictType("protected_type", "受保护类型", 1, "", 0, nowLocal());
        HttpResult result = deleteDictType(lisi, String.valueOf(typeId), 0, "IDEM-CONFIG-019");
        assertApiError(result, 403, 100003, "无操作权限");
        Map<String, Object> row = dictTypeRow(typeId);
        assertThat(((Number) row.get("is_deleted")).intValue()).isZero();
        assertThat(((Number) row.get("version")).intValue()).isZero();
    }
    @Test
    @Tag("AC-CONFIG-01-13")
    void dictTypeCreateAndDictItemDeleteForbiddenWithoutPermission() {
        String lisi = loginWithoutPermissions("lisi");
        long typeId = seedDictType("user_status", "用户状态", 1);
        long itemId = seedDictItem(typeId, "1", "启用", 1, 1);
        int typeCount = activeDictTypeCount();
        HttpResult create = createDictType(lisi, body("dictCode", "forbidden_type", "dictName", "越权类型"),
                "IDEM-CONFIG-020A");
        HttpResult delete = deleteDictItem(lisi, String.valueOf(itemId), 0, "IDEM-CONFIG-020B");
        assertApiError(create, 403, 100003, "无操作权限");
        assertApiError(delete, 403, 100003, "无操作权限");
        assertThat(activeDictTypeCount()).isEqualTo(typeCount);
        Map<String, Object> row = dictItemRow(itemId);
        assertThat(((Number) row.get("is_deleted")).intValue()).isZero();
        assertThat(((Number) row.get("version")).intValue()).isZero();
    }
    @Test
    @Tag("AC-CONFIG-01-14")
    void filterDictTypeByCodeAndDetailReturnsFields() {
        String admin = loginWithPermissions("dict_filter_021", PERMISSION_LIST);
        long typeId = seedDictType("user_status", "用户状态", 1, "备注", 2, nowLocal());
        seedDictType("dict_gender", "性别", 2);
        HttpResult byCode = getDictTypes(admin, "dictCode=user_status");
        assertThat(byCode.body().path("data").path("total").asInt()).isEqualTo(1);
        assertThat(byCode.body().path("data").path("list").get(0).path("dictCode").asText()).isEqualTo("user_status");
        HttpResult missing = getDictTypes(admin, "dictCode=not_exist_code");
        assertThat(missing.status()).isEqualTo(200);
        assertThat(missing.body().path("data").path("total").asInt()).isZero();
        assertThat(missing.body().path("data").path("list").isArray()).isTrue();
        assertThat(missing.body().path("data").path("list").size()).isZero();
        JsonNode detail = getDictTypeDetail(admin, String.valueOf(typeId)).body().path("data");
        assertThat(detail.path("dictTypeId").asText()).isEqualTo(String.valueOf(typeId));
        assertThat(detail.path("dictCode").asText()).isEqualTo("user_status");
        assertThat(detail.path("dictName").asText()).isEqualTo("用户状态");
        assertThat(detail.path("enableStatus").asText()).isEqualTo("ENABLED");
        assertThat(detail.path("remark").asText()).isEqualTo("备注");
        assertThat(detail.path("version").asInt()).isEqualTo(2);
    }
    @Test
    @Tag("AC-CONFIG-01-15")
    void dictWritesAndFailureWriteAuditRecords() {
        String admin = loginWithPermissions("dict_audit_022", PERMISSION_UPDATE, PERMISSION_CREATE,
                PERMISSION_AUDIT_QUERY);
        long typeId = seedDictType("user_status", "用户状态", 1);
        long itemId = seedDictItem(typeId, "1", "启用", 1, 1);
        HttpResult disableType = updateDictType(admin, String.valueOf(typeId), body(
                "dictCode", "user_status", "dictName", "用户状态", "enableStatus", "DISABLED",
                "remark", "", "version", 0), "IDEM-CONFIG-022A");
        HttpResult disableItem = updateDictItem(admin, String.valueOf(itemId), body(
                "itemValue", "1", "itemLabel", "启用", "displayOrder", 1,
                "enableStatus", "DISABLED", "version", 0), "IDEM-CONFIG-022B");
        HttpResult duplicate = createDictType(admin, body("dictCode", "user_status", "dictName", "重复编码"),
                "IDEM-CONFIG-022C");
        assertThat(disableType.status()).isEqualTo(200);
        assertThat(disableItem.status()).isEqualTo(200);
        assertApiError(duplicate, 409, 160001, "字典类型编码已存在");
        HttpResult audit = getOperationLogs(admin, "moduleType=CONFIG&pageSize=200");
        assertThat(audit.status()).isEqualTo(200);
        JsonNode list = audit.body().path("data").path("list");
        JsonNode typeLog = DictWriteMatrixSupport.findAudit(list, "DICT_TYPE", String.valueOf(typeId), "DISABLE", "SUCCESS");
        JsonNode itemLog = DictWriteMatrixSupport.findAudit(list, "DICT_ITEM", String.valueOf(itemId), "DISABLE", "SUCCESS");
        JsonNode failLog = DictWriteMatrixSupport.findAudit(list, "DICT_TYPE", null, "CREATE", "FAILURE");
        assertThat(typeLog).isNotNull();
        assertThat(itemLog).isNotNull();
        assertThat(failLog).isNotNull();
        assertThat(typeLog.path("moduleType").asText()).isEqualTo("CONFIG");
        assertThat(typeLog.path("changeBefore").asText()).contains("ENABLED");
        assertThat(typeLog.path("changeAfter").asText()).contains("DISABLED");
        assertThat(typeLog.path("operatorAccount").asText()).isEqualTo("d***2");
        assertThat(typeLog.path("sourceIp").asText()).isNotBlank();
        assertThat(typeLog.path("operateTime").asText()).isNotBlank();
        assertThat(itemLog.path("changeBefore").asText()).contains("ENABLED");
        assertThat(itemLog.path("changeAfter").asText()).contains("DISABLED");
        assertThat(failLog.path("failureReason").asText()).isEqualTo("字典类型编码已存在");
        assertThat(failLog.path("moduleType").asText()).isEqualTo("CONFIG");
        assertThat(failLog.path("operatorAccount").asText()).isEqualTo("d***2");
    }
    @Test
    @Tag("AC-CONFIG-01-16")
    void dictReadPermissionControlsEnabledItemsAccess() {
        long typeId = seedDictType("user_status", "用户状态", 1);
        seedDictItem(typeId, "1", "启用", 1, 1);
        String reader = loginWithPermissions("reader", PERMISSION_READ);
        String noreader = loginWithoutPermissions("noreader");
        HttpResult allowed = getEnabledDictItems(reader, "user_status", null);
        assertThat(allowed.status()).isEqualTo(200);
        assertThat(allowed.body().path("code").asInt()).isZero();
        assertThat(allowed.body().path("data").path("total").asInt()).isEqualTo(1);
        assertThat(allowed.body().path("data").path("list").isArray()).isTrue();
        HttpResult denied = getEnabledDictItems(noreader, "user_status", null);
        assertApiError(denied, 403, 100003, "无操作权限");
    }
    @Test
    @Tag("AC-CONFIG-01-02")
    void createDictTypeSameKeyReplayReturnsFirstResult() {
        String admin = loginWithPermissions("dict_replay_025", PERMISSION_CREATE);
        Map<String, Object> request = body("dictCode", "replay_dict_025", "dictName", "重放类型");
        HttpResult first = createDictType(admin, request, "IDEM-DICT-025");
        HttpResult replay = createDictType(admin, request, "IDEM-DICT-025");
        assertThat(first.status()).isEqualTo(200);
        assertSameResult(replay, first);
        assertThat(header(replay, "Idempotent-Replay")).isEqualTo("true");
        String typeId = first.body().path("data").path("dictTypeId").asText();
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM config_dict_type WHERE dict_code = ? AND is_deleted = 0",
                Integer.class, "replay_dict_025");
        assertThat(count).isEqualTo(1);
        assertThat(successAuditCount(TARGET_DICT_TYPE, Long.parseLong(typeId), OP_CREATE)).isEqualTo(1);
    }
    @Test
    @Tag("AC-CONFIG-01-02")
    void createDictTypeSameKeyDifferentPayloadConflict() {
        String admin = loginWithPermissions("dict_conflict_026", PERMISSION_CREATE);
        HttpResult first = createDictType(admin,
                body("dictCode", "replay_dict_026", "dictName", "首次名称"), "IDEM-DICT-026");
        assertThat(first.status()).isEqualTo(200);
        HttpResult conflict = createDictType(admin,
                body("dictCode", "replay_dict_026", "dictName", "另一名称"), "IDEM-DICT-026");
        assertApiError(conflict, 409, 100006, "幂等键对应的请求参数不一致");
        assertThat(header(conflict, "Idempotent-Replay")).isNotEqualTo("true");
        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT dict_name FROM config_dict_type WHERE dict_code = ? AND is_deleted = 0",
                "replay_dict_026");
        assertThat(String.valueOf(row.get("dict_name"))).isEqualTo("首次名称");
        long typeId = Long.parseLong(first.body().path("data").path("dictTypeId").asText());
        assertThat(successAuditCount(TARGET_DICT_TYPE, typeId, OP_CREATE)).isEqualTo(1);
    }
    @Test
    @Tag("AC-CONFIG-01-02")
    void createDictTypeCrossUserSameKeyConflict() {
        String admin1 = loginWithPermissions("dict_admin1_027", PERMISSION_CREATE);
        String admin2 = loginWithPermissions("dict_admin2_027", PERMISSION_CREATE);
        HttpResult first = createDictType(admin1,
                body("dictCode", "replay_dict_027", "dictName", "管理员一类型"), "IDEM-DICT-027");
        assertThat(first.status()).isEqualTo(200);
        HttpResult conflict = createDictType(admin2,
                body("dictCode", "replay_dict_027b", "dictName", "管理员二类型"), "IDEM-DICT-027");
        assertApiError(conflict, 409, 100006, "幂等键对应的请求参数不一致");
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM config_dict_type WHERE dict_code = ? AND is_deleted = 0",
                Integer.class, "replay_dict_027b");
        assertThat(count).isZero();
    }
    @Test
    @Tag("AC-CONFIG-01-03")
    void dictTypeWriteStaleVersionConflict() {
        String admin = loginWithPermissions("dict_stale_028", PERMISSION_UPDATE, PERMISSION_DELETE, PERMISSION_LIST);
        long typeId = seedDictType("stale_type", "原名称", 1, "", 3, nowLocal());
        HttpResult update = updateDictType(admin, String.valueOf(typeId), body(
                "dictCode", "stale_type", "dictName", "新名称", "enableStatus", "ENABLED",
                "remark", "", "version", 2), "IDEM-DICT-028A");
        HttpResult delete = deleteDictType(admin, String.valueOf(typeId), 2, "IDEM-DICT-028B");
        assertApiError(update, 409, 100005, "资源状态冲突");
        assertApiError(delete, 409, 100005, "资源状态冲突");
        JsonNode detail = getDictTypeDetail(admin, String.valueOf(typeId)).body().path("data");
        assertThat(detail.path("version").asInt()).isEqualTo(3);
        assertThat(detail.path("dictName").asText()).isEqualTo("原名称");
        assertThat(detail.path("enableStatus").asText()).isEqualTo("ENABLED");
    }
    @Test
    @Tag("AC-CONFIG-01-02")
    void createDictTypeMissingIdempotencyKeyRejected() {
        String admin = loginWithPermissions("dict_nokey_029", PERMISSION_CREATE);
        HttpResult result = createDictType(admin,
                body("dictCode", "noheader_dict_029", "dictName", "缺失幂等键类型"), null);
        assertApiError(result, 400, 100001, "请求参数不合法");
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM config_dict_type WHERE dict_code = ? AND is_deleted = 0",
                Integer.class, "noheader_dict_029");
        assertThat(count).isZero();
    }
    @Test
    @Tag("AC-CONFIG-01-07")
    void dictItemFilterParamOverLengthRejected() {
        String admin = loginWithPermissions("dict_long_030", PERMISSION_LIST);
        long typeId = seedDictType("user_status", "用户状态", 1);
        String longLabel = "a".repeat(129);
        String longValue = "b".repeat(101);
        HttpResult labelResult = listDictItems(admin, String.valueOf(typeId), "itemLabel=" + longLabel);
        HttpResult valueResult = listDictItems(admin, String.valueOf(typeId), "itemValue=" + longValue);
        assertApiError(labelResult, 400, 100001, "请求参数不合法");
        assertApiError(valueResult, 400, 100001, "请求参数不合法");
    }
    @Test
    @Tag("AC-CONFIG-01-02")
    void dictWriteEndpointsIdempotencyMatrix() {
        String admin1 = loginWithPermissions("dict_matrix1_031", PERMISSION_LIST, PERMISSION_CREATE,
                PERMISSION_UPDATE, PERMISSION_DELETE);
        String admin2 = loginWithPermissions("dict_matrix2_031", PERMISSION_LIST, PERMISSION_CREATE,
                PERMISSION_UPDATE, PERMISSION_DELETE);
        DictWriteMatrixSupport.assertCreateTypeMatrix(this, admin1, admin2);
        DictWriteMatrixSupport.assertUpdateTypeMatrix(this, admin1, admin2);
        DictWriteMatrixSupport.assertDeleteTypeMatrix(this, admin1, admin2);
        DictWriteMatrixSupport.assertCreateItemMatrix(this, admin1, admin2);
        DictWriteMatrixSupport.assertUpdateItemMatrix(this, admin1, admin2);
        DictWriteMatrixSupport.assertDeleteItemMatrix(this, admin1, admin2);
    }
    @Test
    @Tag("AC-CONFIG-01-13")
    void dictItemCreateAndUpdateForbiddenWithoutPermission() {
        String lisi = loginWithoutPermissions("lisi");
        long typeId = seedDictType("user_status", "用户状态", 1);
        long itemId = seedDictItem(typeId, "1", "启用", 1, 1);
        HttpResult create = createDictItem(lisi, String.valueOf(typeId), body("itemValue", "2", "itemLabel", "停用", "displayOrder", 2), "IDEM-CONFIG-020C");
        HttpResult update = updateDictItem(lisi, String.valueOf(itemId), body("itemValue", "1", "itemLabel", "越权改名", "displayOrder", 1, "enableStatus", "DISABLED", "version", 0), "IDEM-CONFIG-020D");
        assertApiError(create, 403, 100003, "无操作权限");
        assertApiError(update, 403, 100003, "无操作权限");
        assertThat(activeDictItemCount(typeId)).isEqualTo(1);
        Map<String, Object> row = dictItemRow(itemId);
        assertThat(String.valueOf(row.get("item_label"))).isEqualTo("启用");
        assertThat(((Number) row.get("is_deleted")).intValue()).isZero();
        assertThat(((Number) row.get("version")).intValue()).isZero();
    }
}
