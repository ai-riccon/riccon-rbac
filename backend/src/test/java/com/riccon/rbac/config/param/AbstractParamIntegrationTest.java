package com.riccon.rbac.config.param;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.Map;

import org.springframework.jdbc.support.GeneratedKeyHolder;

import com.riccon.rbac.config.dict.AbstractDictIntegrationTest;

import tools.jackson.databind.JsonNode;

/**
 * 参数模块集成测试夹具：复用平台登录/HTTP/审计夹具，准备 config_param 数据与参数接口调用。
 */
public abstract class AbstractParamIntegrationTest extends AbstractDictIntegrationTest {

    protected static final String PERMISSION_PARAM_LIST = "sys:param:list";
    protected static final String PERMISSION_PARAM_CREATE = "sys:param:create";
    protected static final String PERMISSION_PARAM_UPDATE = "sys:param:update";
    protected static final String PERMISSION_PARAM_STATUS = "sys:param:status";
    protected static final String PERMISSION_PARAM_DELETE = "sys:param:delete";
    protected static final String PERMISSION_PARAM_READ = "sys:param:read";
    public static final int TARGET_PARAM = 7;
    public static final int OP_CREATE = 1;
    public static final int OP_UPDATE = 2;
    public static final int OP_DELETE = 3;
    public static final int OP_ENABLE = 4;
    public static final int OP_DISABLE = 5;

    public long seedParam(String paramCode, String paramName, String paramValue, int enableStatus) {
        return seedParam(paramCode, paramName, paramValue, enableStatus, "", 0, nowLocal());
    }

    public long seedParam(
            String paramCode,
            String paramName,
            String paramValue,
            int enableStatus,
            String remark,
            int version,
            LocalDateTime createTime) {
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO config_param (param_code, param_name, param_value, enable_status, remark, "
                            + "version, is_deleted, delete_token, create_time, update_time) "
                            + "VALUES (?, ?, ?, ?, ?, ?, 0, 0, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, paramCode);
            statement.setString(2, paramName);
            statement.setString(3, paramValue);
            statement.setInt(4, enableStatus);
            statement.setString(5, remark);
            statement.setInt(6, version);
            statement.setObject(7, createTime);
            statement.setObject(8, createTime);
            return statement;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    public HttpResult listParams(String token, String query) {
        String path = query == null || query.isBlank() ? "/v1/params" : "/v1/params?" + query;
        return requestJson("GET", path, null, token, null);
    }

    public HttpResult getParamDetail(String token, String paramId) {
        return requestJson("GET", "/v1/params/" + paramId, null, token, null);
    }

    public HttpResult createParam(String token, Object body, String idempotencyKey) {
        return requestJson("POST", "/v1/params", body, token, idempotencyHeaders(idempotencyKey));
    }

    public HttpResult updateParam(String token, String paramId, Object body, String idempotencyKey) {
        return requestJson("PUT", "/v1/params/" + paramId, body, token, idempotencyHeaders(idempotencyKey));
    }

    public HttpResult updateParamStatus(String token, String paramId, Object body, String idempotencyKey) {
        return requestJson("PUT", "/v1/params/" + paramId + "/status", body, token,
                idempotencyHeaders(idempotencyKey));
    }

    public HttpResult deleteParam(String token, String paramId, Object version, String idempotencyKey) {
        String path = version == null
                ? "/v1/params/" + paramId
                : "/v1/params/" + paramId + "?version=" + version;
        return requestJson("DELETE", path, null, token, idempotencyHeaders(idempotencyKey));
    }

    public HttpResult getParamByCode(String token, String paramCode) {
        return requestJson("GET", "/v1/params/by-code/" + encode(paramCode), null, token, null);
    }

    public Map<String, Object> paramRow(long paramId) {
        return jdbcTemplate.queryForMap("SELECT * FROM config_param WHERE id = ?", paramId);
    }

    public int activeParamCount() {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM config_param WHERE is_deleted = 0", Integer.class);
        return count == null ? 0 : count;
    }

    public int activeParamCountByCode(String paramCode) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM config_param WHERE param_code = ? AND is_deleted = 0",
                Integer.class,
                paramCode);
        return count == null ? 0 : count;
    }

    public static JsonNode findAudit(
            JsonNode list, String targetType, String targetId, String operationType, String resultStatus) {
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

    @Override
    public Map<String, Object> body(Object... pairs) {
        return super.body(pairs);
    }

    @Override
    public void assertApiError(HttpResult result, int status, int code, String message) {
        super.assertApiError(result, status, code, message);
    }

    @Override
    public void assertSameResult(HttpResult replay, HttpResult first) {
        super.assertSameResult(replay, first);
    }

    @Override
    public int successAuditCount(int targetType, long targetId, int operationType) {
        return super.successAuditCount(targetType, targetId, operationType);
    }
}
