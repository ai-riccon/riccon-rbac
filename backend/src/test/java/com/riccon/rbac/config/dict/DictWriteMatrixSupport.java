package com.riccon.rbac.config.dict;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import tools.jackson.databind.JsonNode;

/**
 * 字典写接口幂等重放与冲突矩阵测试支撑（TC-CONFIG-01-031），由 DictApiIT 调用以保持测试类精简。
 */
public final class DictWriteMatrixSupport {

    private DictWriteMatrixSupport() {
    }

    public static void assertCreateTypeMatrix(AbstractDictIntegrationTest test, String admin1, String admin2) {
        String key = "IDEM-DICT-031-CREATE-TYPE";
        Map<String, Object> request = test.body("dictCode", "matrix_type", "dictName", "矩阵类型");
        AbstractDictIntegrationTest.HttpResult first = test.createDictType(admin1, request, key);
        assertThat(first.status()).isEqualTo(200);
        AbstractDictIntegrationTest.HttpResult replay = test.createDictType(admin1, request, key);
        test.assertSameResult(replay, first);
        assertThat(test.idempotentReplayHeader(replay)).isEqualTo("true");
        test.assertApiError(test.createDictType(admin1,
                test.body("dictCode", "matrix_type", "dictName", "矩阵类型改"), key),
                409, 100006, "幂等键对应的请求参数不一致");
        test.assertApiError(test.createDictType(admin2,
                test.body("dictCode", "matrix_type_b", "dictName", "矩阵类型B"), key),
                409, 100006, "幂等键对应的请求参数不一致");
        long typeId = Long.parseLong(first.body().path("data").path("dictTypeId").asText());
        assertThat(test.successAuditCount(AbstractDictIntegrationTest.TARGET_DICT_TYPE, typeId,
                AbstractDictIntegrationTest.OP_CREATE)).isEqualTo(1);
    }

    public static void assertUpdateTypeMatrix(AbstractDictIntegrationTest test, String admin1, String admin2) {
        String key = "IDEM-DICT-031-UPDATE-TYPE";
        long typeId = test.seedDictType("matrix_update_type", "原类型", 1);
        Map<String, Object> request = test.body("dictCode", "matrix_update_type", "dictName", "更新后类型",
                "enableStatus", "ENABLED", "remark", "矩阵备注", "version", 0);
        AbstractDictIntegrationTest.HttpResult first = test.updateDictType(admin1, String.valueOf(typeId), request, key);
        assertThat(first.status()).isEqualTo(200);
        AbstractDictIntegrationTest.HttpResult replay = test.updateDictType(admin1, String.valueOf(typeId), request, key);
        test.assertSameResult(replay, first);
        assertThat(test.idempotentReplayHeader(replay)).isEqualTo("true");
        test.assertApiError(test.updateDictType(admin1, String.valueOf(typeId), test.body(
                "dictCode", "matrix_update_type", "dictName", "改名冲突", "enableStatus", "ENABLED",
                "remark", "矩阵备注", "version", 0), key), 409, 100006, "幂等键对应的请求参数不一致");
        test.assertApiError(test.updateDictType(admin2, String.valueOf(typeId), request, key),
                409, 100006, "幂等键对应的请求参数不一致");
        Map<String, Object> row = test.dictTypeRow(typeId);
        assertThat(String.valueOf(row.get("dict_name"))).isEqualTo("更新后类型");
        assertThat(((Number) row.get("version")).intValue()).isEqualTo(1);
        assertThat(test.successAuditCount(AbstractDictIntegrationTest.TARGET_DICT_TYPE, typeId,
                AbstractDictIntegrationTest.OP_UPDATE)).isEqualTo(1);
    }

    public static void assertDeleteTypeMatrix(AbstractDictIntegrationTest test, String admin1, String admin2) {
        String key = "IDEM-DICT-031-DELETE-TYPE";
        long typeId = test.seedDictType("matrix_delete_type", "待删类型", 1);
        AbstractDictIntegrationTest.HttpResult first = test.deleteDictType(admin1, String.valueOf(typeId), 0, key);
        assertThat(first.status()).isEqualTo(200);
        AbstractDictIntegrationTest.HttpResult replay = test.deleteDictType(admin1, String.valueOf(typeId), 0, key);
        test.assertSameResult(replay, first);
        assertThat(test.idempotentReplayHeader(replay)).isEqualTo("true");
        test.assertApiError(test.deleteDictType(admin1, String.valueOf(typeId), 1, key),
                409, 100006, "幂等键对应的请求参数不一致");
        test.assertApiError(test.deleteDictType(admin2, String.valueOf(typeId), 0, key),
                409, 100006, "幂等键对应的请求参数不一致");
        assertThat(((Number) test.dictTypeRow(typeId).get("is_deleted")).intValue()).isEqualTo(1);
        assertThat(test.successAuditCount(AbstractDictIntegrationTest.TARGET_DICT_TYPE, typeId,
                AbstractDictIntegrationTest.OP_DELETE)).isEqualTo(1);
    }

    public static void assertCreateItemMatrix(AbstractDictIntegrationTest test, String admin1, String admin2) {
        String key = "IDEM-DICT-031-CREATE-ITEM";
        long typeId = test.seedDictType("matrix_item_type", "矩阵类型", 1);
        Map<String, Object> request = test.body("itemLabel", "标签A", "itemValue", "v1", "displayOrder", 1);
        AbstractDictIntegrationTest.HttpResult first = test.createDictItem(admin1, String.valueOf(typeId), request, key);
        assertThat(first.status()).isEqualTo(200);
        AbstractDictIntegrationTest.HttpResult replay = test.createDictItem(admin1, String.valueOf(typeId), request, key);
        test.assertSameResult(replay, first);
        assertThat(test.idempotentReplayHeader(replay)).isEqualTo("true");
        test.assertApiError(test.createDictItem(admin1, String.valueOf(typeId), test.body(
                "itemLabel", "标签B", "itemValue", "v1", "displayOrder", 1), key),
                409, 100006, "幂等键对应的请求参数不一致");
        test.assertApiError(test.createDictItem(admin2, String.valueOf(typeId), request, key),
                409, 100006, "幂等键对应的请求参数不一致");
        long itemId = Long.parseLong(first.body().path("data").path("dictItemId").asText());
        assertThat(test.successAuditCount(AbstractDictIntegrationTest.TARGET_DICT_ITEM, itemId,
                AbstractDictIntegrationTest.OP_CREATE)).isEqualTo(1);
    }

    public static void assertUpdateItemMatrix(AbstractDictIntegrationTest test, String admin1, String admin2) {
        String key = "IDEM-DICT-031-UPDATE-ITEM";
        long typeId = test.seedDictType("matrix_item_update_type", "矩阵类型", 1);
        long itemId = test.seedDictItem(typeId, "v1", "标签A", 1, 1);
        Map<String, Object> request = test.body("itemValue", "v1", "itemLabel", "标签B", "displayOrder", 2,
                "enableStatus", "ENABLED", "version", 0);
        AbstractDictIntegrationTest.HttpResult first = test.updateDictItem(admin1, String.valueOf(itemId), request, key);
        assertThat(first.status()).isEqualTo(200);
        AbstractDictIntegrationTest.HttpResult replay = test.updateDictItem(admin1, String.valueOf(itemId), request, key);
        test.assertSameResult(replay, first);
        assertThat(test.idempotentReplayHeader(replay)).isEqualTo("true");
        test.assertApiError(test.updateDictItem(admin1, String.valueOf(itemId), test.body(
                "itemValue", "v1", "itemLabel", "标签C", "displayOrder", 2,
                "enableStatus", "ENABLED", "version", 0), key), 409, 100006, "幂等键对应的请求参数不一致");
        test.assertApiError(test.updateDictItem(admin2, String.valueOf(itemId), request, key),
                409, 100006, "幂等键对应的请求参数不一致");
        assertThat(String.valueOf(test.dictItemRow(itemId).get("item_label"))).isEqualTo("标签B");
        assertThat(test.successAuditCount(AbstractDictIntegrationTest.TARGET_DICT_ITEM, itemId,
                AbstractDictIntegrationTest.OP_UPDATE)).isEqualTo(1);
    }

    public static void assertDeleteItemMatrix(AbstractDictIntegrationTest test, String admin1, String admin2) {
        String key = "IDEM-DICT-031-DELETE-ITEM";
        long typeId = test.seedDictType("matrix_item_delete_type", "矩阵类型", 1);
        long itemId = test.seedDictItem(typeId, "v1", "标签A", 1, 1);
        AbstractDictIntegrationTest.HttpResult first = test.deleteDictItem(admin1, String.valueOf(itemId), 0, key);
        assertThat(first.status()).isEqualTo(200);
        AbstractDictIntegrationTest.HttpResult replay = test.deleteDictItem(admin1, String.valueOf(itemId), 0, key);
        test.assertSameResult(replay, first);
        assertThat(test.idempotentReplayHeader(replay)).isEqualTo("true");
        test.assertApiError(test.deleteDictItem(admin1, String.valueOf(itemId), 1, key),
                409, 100006, "幂等键对应的请求参数不一致");
        test.assertApiError(test.deleteDictItem(admin2, String.valueOf(itemId), 0, key),
                409, 100006, "幂等键对应的请求参数不一致");
        assertThat(((Number) test.dictItemRow(itemId).get("is_deleted")).intValue()).isEqualTo(1);
        assertThat(test.successAuditCount(AbstractDictIntegrationTest.TARGET_DICT_ITEM, itemId,
                AbstractDictIntegrationTest.OP_DELETE)).isEqualTo(1);
    }

    public static JsonNode findAudit(JsonNode list, String targetType, String targetId, String operationType,
            String resultStatus) {
        for (JsonNode item : list) {
            if (targetType.equals(item.path("targetType").asText())
                    && (targetId == null || targetId.equals(item.path("targetId").asText()))
                    && operationType.equals(item.path("operationType").asText())
                    && resultStatus.equals(item.path("resultStatus").asText())) {
                return item;
            }
        }
        return null;
    }

    public static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
