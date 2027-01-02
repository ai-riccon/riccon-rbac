package com.riccon.rbac.config.param;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

/**
 * 参数写接口幂等重放与冲突矩阵测试支撑（TC-CONFIG-02-022），由 ParamApiIT 调用以保持测试类精简。
 */
public final class ParamWriteMatrixSupport {

    private ParamWriteMatrixSupport() {
    }

    public static void assertCreateMatrix(AbstractParamIntegrationTest test, String admin1, String admin2) {
        String key = "IDEM-PARAM-022-CREATE";
        Map<String, Object> request = test.body(
                "paramCode", "matrix.param.create", "paramName", "矩阵参数", "paramValue", "10");
        AbstractParamIntegrationTest.HttpResult first = test.createParam(admin1, request, key);
        assertThat(first.status()).isEqualTo(200);
        AbstractParamIntegrationTest.HttpResult replay = test.createParam(admin1, request, key);
        test.assertSameResult(replay, first);
        assertThat(test.idempotentReplayHeader(replay)).isEqualTo("true");
        test.assertApiError(test.createParam(admin1,
                test.body("paramCode", "matrix.param.create", "paramName", "矩阵参数", "paramValue", "99"), key),
                409, 100006, "幂等键对应的请求参数不一致");
        test.assertApiError(test.createParam(admin2,
                test.body("paramCode", "matrix.param.create.b", "paramName", "矩阵参数B", "paramValue", "10"), key),
                409, 100006, "幂等键对应的请求参数不一致");
        long paramId = Long.parseLong(first.body().path("data").path("paramId").asText());
        assertThat(test.activeParamCountByCode("matrix.param.create")).isEqualTo(1);
        assertThat(test.successAuditCount(AbstractParamIntegrationTest.TARGET_PARAM, paramId,
                AbstractParamIntegrationTest.OP_CREATE)).isEqualTo(1);
    }

    public static void assertUpdateMatrix(AbstractParamIntegrationTest test, String admin1, String admin2) {
        String key = "IDEM-PARAM-022-UPDATE";
        long paramId = test.seedParam("matrix.param.update", "原参数", "10", 1);
        Map<String, Object> request = test.body(
                "paramName", "更新参数", "paramValue", "20", "remark", "矩阵备注", "version", 0);
        AbstractParamIntegrationTest.HttpResult first =
                test.updateParam(admin1, String.valueOf(paramId), request, key);
        assertThat(first.status()).isEqualTo(200);
        AbstractParamIntegrationTest.HttpResult replay =
                test.updateParam(admin1, String.valueOf(paramId), request, key);
        test.assertSameResult(replay, first);
        assertThat(test.idempotentReplayHeader(replay)).isEqualTo("true");
        test.assertApiError(test.updateParam(admin1, String.valueOf(paramId), test.body(
                "paramName", "改名冲突", "paramValue", "20", "remark", "矩阵备注", "version", 0), key),
                409, 100006, "幂等键对应的请求参数不一致");
        test.assertApiError(test.updateParam(admin2, String.valueOf(paramId), request, key),
                409, 100006, "幂等键对应的请求参数不一致");
        Map<String, Object> row = test.paramRow(paramId);
        assertThat(String.valueOf(row.get("param_name"))).isEqualTo("更新参数");
        assertThat(String.valueOf(row.get("param_value"))).isEqualTo("20");
        assertThat(((Number) row.get("version")).intValue()).isEqualTo(1);
        assertThat(test.successAuditCount(AbstractParamIntegrationTest.TARGET_PARAM, paramId,
                AbstractParamIntegrationTest.OP_UPDATE)).isEqualTo(1);
    }

    public static void assertStatusMatrix(AbstractParamIntegrationTest test, String admin1, String admin2) {
        String key = "IDEM-PARAM-022-STATUS";
        long paramId = test.seedParam("matrix.param.status", "状态参数", "10", 1);
        Map<String, Object> request = test.body("enableStatus", "DISABLED", "version", 0);
        AbstractParamIntegrationTest.HttpResult first =
                test.updateParamStatus(admin1, String.valueOf(paramId), request, key);
        assertThat(first.status()).isEqualTo(200);
        AbstractParamIntegrationTest.HttpResult replay =
                test.updateParamStatus(admin1, String.valueOf(paramId), request, key);
        test.assertSameResult(replay, first);
        assertThat(test.idempotentReplayHeader(replay)).isEqualTo("true");
        test.assertApiError(test.updateParamStatus(admin1, String.valueOf(paramId),
                test.body("enableStatus", "DISABLED", "version", 1), key), 409, 100006, "幂等键对应的请求参数不一致");
        test.assertApiError(test.updateParamStatus(admin2, String.valueOf(paramId), request, key),
                409, 100006, "幂等键对应的请求参数不一致");
        Map<String, Object> row = test.paramRow(paramId);
        assertThat(((Number) row.get("enable_status")).intValue()).isEqualTo(2);
        assertThat(((Number) row.get("version")).intValue()).isEqualTo(1);
        assertThat(test.successAuditCount(AbstractParamIntegrationTest.TARGET_PARAM, paramId,
                AbstractParamIntegrationTest.OP_DISABLE)).isEqualTo(1);
    }

    public static void assertDeleteMatrix(AbstractParamIntegrationTest test, String admin1, String admin2) {
        String key = "IDEM-PARAM-022-DELETE";
        long paramId = test.seedParam("matrix.param.delete", "删除参数", "10", 1);
        AbstractParamIntegrationTest.HttpResult first =
                test.deleteParam(admin1, String.valueOf(paramId), 0, key);
        assertThat(first.status()).isEqualTo(200);
        AbstractParamIntegrationTest.HttpResult replay =
                test.deleteParam(admin1, String.valueOf(paramId), 0, key);
        test.assertSameResult(replay, first);
        assertThat(test.idempotentReplayHeader(replay)).isEqualTo("true");
        test.assertApiError(test.deleteParam(admin1, String.valueOf(paramId), 1, key),
                409, 100006, "幂等键对应的请求参数不一致");
        test.assertApiError(test.deleteParam(admin2, String.valueOf(paramId), 0, key),
                409, 100006, "幂等键对应的请求参数不一致");
        Map<String, Object> row = test.paramRow(paramId);
        assertThat(((Number) row.get("is_deleted")).intValue()).isEqualTo(1);
        assertThat(((Number) row.get("delete_token")).longValue()).isEqualTo(paramId);
        assertThat(test.successAuditCount(AbstractParamIntegrationTest.TARGET_PARAM, paramId,
                AbstractParamIntegrationTest.OP_DELETE)).isEqualTo(1);
    }
}
