package com.riccon.rbac.audit;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.support.GeneratedKeyHolder;

import com.riccon.rbac.platform.AbstractIntegrationTest.HttpResult;

import tools.jackson.databind.JsonNode;

/**
 * 跨模块审计留痕核验集成测试：覆盖 AC-AUDIT-01-05 与 AC-AUDIT-01-08 的角色授权、字典删除、
 * 用户停用、参数停用与数据范围变更审计记录完整性。
 */
abstract class AbstractAuditCrossModuleIT extends AbstractAuditFullAccountIT {

    private static final String PERM_ROLE_ASSIGN = "sys:role:assign-permissions";
    private static final String PERM_ROLE_DATA_SCOPE = "sys:role:data-scope";
    private static final String PERM_DICT_DELETE = "sys:dict:delete";
    private static final String PERM_USER_STATUS = "sys:user:status";
    private static final String PERM_PARAM_STATUS = "sys:param:status";

    @Test
    @Tag("AC-AUDIT-01-05")
    void assignRoleMenusAuditRecordsBeforeAfterDiff() {
        long roleId = seedRole("ROLE_AUDIT_006", 1, 4);
        long menuBefore = insertMenuNode("audit006_m0", "sys:test:audit006-m0");
        long menuAdded = insertMenuNode("audit006_m1", "sys:test:audit006-m1");
        jdbcTemplate.update("INSERT INTO role_menu (role_id, menu_id) VALUES (?, ?)", roleId, menuBefore);
        String admin = loginAuditAdmin("admin", PERM_ROLE_ASSIGN, PERM_AUDIT_QUERY);

        HttpResult assigned = request("PUT", "/v1/roles/" + roleId + "/menus",
                Map.of("menuIds", List.of(String.valueOf(menuBefore), String.valueOf(menuAdded)), "version", 0),
                admin, idempotency("IDEM-AUDIT-006-MENUS"));
        assertThat(assigned.status()).as(assigned.rawBody()).isEqualTo(200);
        assertThat(assigned.body().path("code").asInt()).isZero();

        HttpResult logs = getOperationLogs(
                admin, "moduleType=ROLE&operationType=ASSIGN_PERMISSION&pageSize=20");
        assertThat(logs.status()).as(logs.rawBody()).isEqualTo(200);
        JsonNode data = logs.body().path("data");
        assertThat(data.path("total").asInt()).isEqualTo(1);
        JsonNode item = data.path("list").get(0);
        assertThat(item.path("moduleType").asText()).isEqualTo("ROLE");
        assertThat(item.path("operationType").asText()).isEqualTo("ASSIGN_PERMISSION");
        assertThat(item.path("targetType").asText()).isEqualTo("ROLE");
        assertThat(item.path("targetId").asText()).isEqualTo(String.valueOf(roleId));
        assertThat(item.path("resultStatus").asText()).isEqualTo("SUCCESS");
        assertThat(item.path("operatorAccount").asText()).isEqualTo("a***n");
        assertThat(item.path("sourceIp").asText()).isNotBlank();
        assertThat(item.path("operateTime").asText()).isNotBlank();
        assertThat(item.path("changeBefore").asText())
                .contains("\"menuIds\":[\"" + menuBefore + "\"]")
                .doesNotContain(String.valueOf(menuAdded));
        assertThat(item.path("changeAfter").asText())
                .contains("\"menuIds\":[\"" + menuBefore + "\",\"" + menuAdded + "\"]");
    }

    @Test
    @Tag("AC-AUDIT-01-05")
    void deleteDictItemAuditRecordsBeforeValue() {
        long dictTypeId = insertWithKey(
                "INSERT INTO config_dict_type (dict_code, dict_name, enable_status, remark) VALUES (?, ?, 1, '')",
                "audit006_dict_type", "审计字典类型");
        long dictItemId = insertWithKey(
                "INSERT INTO config_dict_item (dict_type_id, item_value, item_label, display_order, enable_status) "
                        + "VALUES (?, ?, ?, 1, 1)",
                dictTypeId, "0", "停用");
        String admin = loginAuditAdmin("admin", PERM_DICT_DELETE, PERM_AUDIT_QUERY);

        HttpResult deleted = request("DELETE", "/v1/dict-items/" + dictItemId + "?version=0", null, admin,
                idempotency("IDEM-AUDIT-007-DICT"));
        assertThat(deleted.status()).as(deleted.rawBody()).isEqualTo(200);
        assertThat(deleted.body().path("code").asInt()).isZero();
        assertThat(deleted.body().path("data").isNull()).isTrue();

        HttpResult logs = getOperationLogs(admin, "moduleType=CONFIG&operationType=DELETE&pageSize=20");
        assertThat(logs.status()).as(logs.rawBody()).isEqualTo(200);
        JsonNode data = logs.body().path("data");
        assertThat(data.path("total").asInt()).isEqualTo(1);
        JsonNode item = data.path("list").get(0);
        assertThat(item.path("moduleType").asText()).isEqualTo("CONFIG");
        assertThat(item.path("operationType").asText()).isEqualTo("DELETE");
        assertThat(item.path("targetType").asText()).isEqualTo("DICT_ITEM");
        assertThat(item.path("targetId").asText()).isEqualTo(String.valueOf(dictItemId));
        assertThat(item.path("resultStatus").asText()).isEqualTo("SUCCESS");
        assertThat(item.path("operatorAccount").asText()).isEqualTo("a***n");
        assertThat(item.path("sourceIp").asText()).isNotBlank();
        assertThat(item.path("changeBefore").asText())
                .contains("\"itemValue\":\"0\"")
                .contains("\"itemLabel\":\"停用\"");
        assertThat(item.path("changeAfter").asText()).contains("\"isDeleted\":true");
    }

    @Test
    @Tag("AC-AUDIT-01-08")
    void disableUserDisableParamUpdateRoleScopeAuditBeforeAfter() {
        long targetUserId = seedUserSimple("targetuser", "目标用户", 1, PWD_VALID_8);
        long paramId = insertWithKey(
                "INSERT INTO config_param (param_code, param_name, param_value, enable_status, remark) "
                        + "VALUES (?, ?, ?, 1, '')",
                "sys.upload.limit", "上传上限", "10");
        long roleId = seedRole("ROLE_AUDIT_010", 1, 4);
        String admin = loginAuditAdmin(
                "admin", PERM_USER_STATUS, PERM_PARAM_STATUS, PERM_ROLE_DATA_SCOPE, PERM_AUDIT_QUERY);

        HttpResult userDisabled = request("PUT", "/v1/users/" + targetUserId + "/status",
                Map.of("enableStatus", "DISABLED", "version", 0), admin, idempotency("IDEM-AUDIT-010-USER"));
        assertThat(userDisabled.status()).as(userDisabled.rawBody()).isEqualTo(200);
        assertThat(userDisabled.body().path("code").asInt()).isZero();

        HttpResult paramDisabled = request("PUT", "/v1/params/" + paramId + "/status",
                Map.of("enableStatus", "DISABLED", "version", 0), admin, idempotency("IDEM-AUDIT-010-PARAM"));
        assertThat(paramDisabled.status()).as(paramDisabled.rawBody()).isEqualTo(200);
        assertThat(paramDisabled.body().path("code").asInt()).isZero();

        HttpResult roleScoped = request("PUT", "/v1/roles/" + roleId + "/data-scope",
                Map.of("dataScopeType", "DEPT_AND_CHILDREN", "customDeptIds", List.of(), "version", 0),
                admin, idempotency("IDEM-AUDIT-010-ROLE"));
        assertThat(roleScoped.status()).as(roleScoped.rawBody()).isEqualTo(200);
        assertThat(roleScoped.body().path("code").asInt()).isZero();

        HttpResult logs = getOperationLogs(admin, "pageSize=200");
        assertThat(logs.status()).as(logs.rawBody()).isEqualTo(200);
        JsonNode data = logs.body().path("data");
        assertThat(data.path("total").asInt()).isEqualTo(3);

        JsonNode userItem = findById(data.path("list"), "DISABLE", "USER", String.valueOf(targetUserId));
        assertAuditFields(userItem);
        assertThat(userItem.path("changeBefore").asText()).contains("\"enableStatus\":\"ENABLED\"");
        assertThat(userItem.path("changeAfter").asText()).contains("\"enableStatus\":\"DISABLED\"");

        JsonNode paramItem = findById(data.path("list"), "DISABLE", "PARAM", String.valueOf(paramId));
        assertAuditFields(paramItem);
        assertThat(paramItem.path("changeBefore").asText())
                .contains("\"paramCode\":\"sys.upload.limit\"")
                .contains("\"enableStatus\":\"ENABLED\"");
        assertThat(paramItem.path("changeAfter").asText()).contains("\"enableStatus\":\"DISABLED\"");

        JsonNode roleItem = findById(data.path("list"), "UPDATE_DATA_SCOPE", "ROLE", String.valueOf(roleId));
        assertAuditFields(roleItem);
        assertThat(roleItem.path("changeBefore").asText()).contains("\"dataScopeType\":\"SELF\"");
        assertThat(roleItem.path("changeAfter").asText()).contains("\"dataScopeType\":\"DEPT_AND_CHILDREN\"");
    }

    private void assertAuditFields(JsonNode item) {
        assertThat(item.path("resultStatus").asText()).isEqualTo("SUCCESS");
        assertThat(item.path("operatorAccount").asText()).isEqualTo("a***n");
        assertThat(item.path("operateTime").asText()).isNotBlank();
        assertThat(item.path("sourceIp").asText()).isNotBlank();
    }

    private JsonNode findById(JsonNode list, String operationType, String targetType, String targetId) {
        for (JsonNode node : list) {
            if (operationType.equals(node.path("operationType").asText())
                    && targetType.equals(node.path("targetType").asText())
                    && targetId.equals(node.path("targetId").asText())) {
                return node;
            }
        }
        throw new AssertionError("缺少审计记录 operationType=" + operationType + " targetId=" + targetId);
    }

    private long insertMenuNode(String menuName, String permissionCode) {
        return insertWithKey(
                "INSERT INTO menu_node (parent_id, menu_name, menu_type, permission_code, display_order, enable_status) "
                        + "VALUES (0, ?, 2, ?, 1, 1)",
                menuName, permissionCode);
    }

    private long insertWithKey(String sql, Object... args) {
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            for (int i = 0; i < args.length; i++) {
                statement.setObject(i + 1, args[i]);
            }
            return statement;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }
}
