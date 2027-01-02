package com.riccon.rbac.config.dict;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * 字典项列表筛选集成测试：itemLabel 应用层包含匹配、itemValue 精确匹配、组合 AND 与空白视同未传。
 */
class DictItemFilterIT extends AbstractDictIntegrationTest {

    @Test
    @Tag("AC-CONFIG-01-04")
    void listDictItemsFiltersByLabelContainsAndValueExact() {
        String admin = loginWithPermissions("dict_filter_items_032", PERMISSION_LIST);
        long typeId = seedDictType("user_status", "用户状态", 1);
        seedDictItem(typeId, "1", "已启用用户", 1, 1);
        seedDictItem(typeId, "2", "启用中用户", 2, 1);
        seedDictItem(typeId, "3", "已停用用户", 3, 2);
        HttpResult byLabel = listDictItems(admin, String.valueOf(typeId),
                "itemLabel=" + DictWriteMatrixSupport.encode("启用"));
        assertThat(byLabel.body().path("data").path("total").asInt()).isEqualTo(2);
        assertThat(byLabel.body().path("data").path("list").get(0).path("itemValue").asText()).isEqualTo("1");
        assertThat(byLabel.body().path("data").path("list").get(1).path("itemValue").asText()).isEqualTo("2");
        HttpResult byValue = listDictItems(admin, String.valueOf(typeId), "itemValue=3");
        assertThat(byValue.body().path("data").path("total").asInt()).isEqualTo(1);
        assertThat(byValue.body().path("data").path("list").get(0).path("itemLabel").asText())
                .isEqualTo("已停用用户");
        HttpResult combined = listDictItems(admin, String.valueOf(typeId),
                "itemLabel=" + DictWriteMatrixSupport.encode("启用") + "&itemValue=2");
        assertThat(combined.body().path("data").path("total").asInt()).isEqualTo(1);
        assertThat(combined.body().path("data").path("list").get(0).path("itemValue").asText()).isEqualTo("2");
        HttpResult whitespace = listDictItems(admin, String.valueOf(typeId),
                "itemLabel=" + DictWriteMatrixSupport.encode("   ") + "&itemValue="
                        + DictWriteMatrixSupport.encode(" "));
        assertThat(whitespace.body().path("data").path("total").asInt()).isEqualTo(3);
    }
}
