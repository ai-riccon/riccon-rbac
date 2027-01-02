package com.riccon.rbac.config.dict;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.riccon.rbac.config.dict.application.DictRequestParser;
import com.riccon.rbac.config.dict.domain.DictEnableStatus;
import com.riccon.rbac.config.dict.domain.DictError;
import com.riccon.rbac.config.dict.domain.DictRuleException;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * 字典请求参数解析单元测试：分页边界、状态缺省与非法值错误码、筛选长度与字段必填规则。
 */
class DictRequestParserTest {

    @Test
    @Tag("AC-CONFIG-01-01")
    void parsePagingAppliesDefaultsAndRejectsOffsetOverflow() {
        assertThat(DictRequestParser.parsePaging(null, null)).containsExactly(1, 20, 0);
        assertThat(DictRequestParser.parsePaging(3, 50)).containsExactly(3, 50, 100);
        assertThatThrownBy(() -> DictRequestParser.parsePaging(1, 201))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ApiErrorCode.COMMON_INVALID_PARAM);
        assertThatThrownBy(() -> DictRequestParser.parsePaging(52, 200))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ApiErrorCode.COMMON_INVALID_PARAM);
    }

    @Test
    @Tag("AC-CONFIG-01-03")
    void parseCreateStatusDefaultsEnabledAndRejectsInvalidWith160008() {
        assertThat(DictRequestParser.parseCreateStatus(null)).isEqualTo(DictEnableStatus.ENABLED);
        assertThat(DictRequestParser.parseCreateStatus("DISABLED")).isEqualTo(DictEnableStatus.DISABLED);
        assertThatThrownBy(() -> DictRequestParser.parseCreateStatus("PAUSED"))
                .isInstanceOf(DictRuleException.class)
                .extracting(ex -> ((DictRuleException) ex).getError())
                .isEqualTo(DictError.CONFIG_STATUS_INVALID);
        assertThatThrownBy(() -> DictRequestParser.parseRequiredStatus(null))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ApiErrorCode.COMMON_INVALID_PARAM);
    }

    @Test
    @Tag("AC-CONFIG-01-03")
    void validateTypeNameAndCodeEnforceRequiredAndLengthRules() {
        assertThatThrownBy(() -> DictRequestParser.validateTypeName(" "))
                .isInstanceOf(DictRuleException.class)
                .extracting(ex -> ((DictRuleException) ex).getError())
                .isEqualTo(DictError.DICT_TYPE_NAME_REQUIRED);
        assertThatThrownBy(() -> DictRequestParser.validateTypeName("x".repeat(129)))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ApiErrorCode.COMMON_INVALID_PARAM);
        assertThatThrownBy(() -> DictRequestParser.validateTypeCode(""))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ApiErrorCode.COMMON_INVALID_PARAM);
        assertThat(DictRequestParser.normalizeRemark(null)).isEmpty();
        assertThat(DictRequestParser.normalizeRemark("备注")).isEqualTo("备注");
    }

    @Test
    @Tag("AC-CONFIG-01-05")
    void validateItemFieldsReturnSpecificErrorCodes() {
        assertThatThrownBy(() -> DictRequestParser.validateItemValue(" "))
                .isInstanceOf(DictRuleException.class)
                .extracting(ex -> ((DictRuleException) ex).getError())
                .isEqualTo(DictError.DICT_ITEM_VALUE_REQUIRED);
        assertThatThrownBy(() -> DictRequestParser.validateItemLabel(""))
                .isInstanceOf(DictRuleException.class)
                .extracting(ex -> ((DictRuleException) ex).getError())
                .isEqualTo(DictError.DICT_ITEM_LABEL_REQUIRED);
        assertThatThrownBy(() -> DictRequestParser.validateDisplayOrder(0))
                .isInstanceOf(DictRuleException.class)
                .extracting(ex -> ((DictRuleException) ex).getError())
                .isEqualTo(DictError.DICT_ITEM_DISPLAY_ORDER_INVALID);
        assertThatThrownBy(() -> DictRequestParser.validateDisplayOrder(null))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ApiErrorCode.COMMON_INVALID_PARAM);
    }

    @Test
    @Tag("AC-CONFIG-01-07")
    void normalizeItemFiltersTreatBlankAsAbsentAndRejectOverLength() {
        assertThat(DictRequestParser.normalizeItemLabel("   ")).isNull();
        assertThat(DictRequestParser.normalizeItemValue("")).isNull();
        assertThat(DictRequestParser.normalizeItemLabel("启用")).isEqualTo("启用");
        assertThatThrownBy(() -> DictRequestParser.normalizeItemLabel("x".repeat(129)))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> DictRequestParser.normalizeItemValue("x".repeat(101)))
                .isInstanceOf(BusinessException.class);
        assertThat(DictRequestParser.parseOptionalStatusFilter("DISABLED")).isEqualTo(DictEnableStatus.DISABLED);
        assertThat(DictRequestParser.parseOptionalStatusFilter(" ")).isNull();
    }
}
