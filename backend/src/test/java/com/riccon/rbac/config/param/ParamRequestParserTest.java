package com.riccon.rbac.config.param;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.riccon.rbac.config.param.application.ParamRequestParser;
import com.riccon.rbac.config.param.domain.ParamEnableStatus;
import com.riccon.rbac.config.param.domain.ParamError;
import com.riccon.rbac.config.param.domain.ParamRuleException;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * 参数请求参数解析单元测试：分页边界、状态缺省与非法值错误码、必填与长度规则、编码不可修改。
 */
class ParamRequestParserTest {

    @Test
    @Tag("AC-CONFIG-02-01")
    void parsePagingAppliesDefaultsAndRejectsOffsetOverflow() {
        assertThat(ParamRequestParser.parsePaging(null, null)).containsExactly(1, 20, 0);
        assertThat(ParamRequestParser.parsePaging(3, 50)).containsExactly(3, 50, 100);
        assertThatThrownBy(() -> ParamRequestParser.parsePaging(0, 20))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ApiErrorCode.COMMON_INVALID_PARAM);
        assertThatThrownBy(() -> ParamRequestParser.parsePaging(1, 201))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ApiErrorCode.COMMON_INVALID_PARAM);
        assertThatThrownBy(() -> ParamRequestParser.parsePaging(52, 200))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ApiErrorCode.COMMON_INVALID_PARAM);
    }

    @Test
    @Tag("AC-CONFIG-02-03")
    void parseCreateStatusDefaultsEnabledAndRejectsInvalidWith160008() {
        assertThat(ParamRequestParser.parseCreateStatus(null)).isEqualTo(ParamEnableStatus.ENABLED);
        assertThat(ParamRequestParser.parseCreateStatus("DISABLED")).isEqualTo(ParamEnableStatus.DISABLED);
        assertThatThrownBy(() -> ParamRequestParser.parseCreateStatus("PAUSED"))
                .isInstanceOf(ParamRuleException.class)
                .extracting(ex -> ((ParamRuleException) ex).getError())
                .isEqualTo(ParamError.CONFIG_STATUS_INVALID);
        assertThatThrownBy(() -> ParamRequestParser.parseRequiredStatus(null))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ApiErrorCode.COMMON_INVALID_PARAM);
    }

    @Test
    @Tag("AC-CONFIG-02-03")
    void validateParamNameValueAndCodeEnforceRequiredLengthRules() {
        assertThatThrownBy(() -> ParamRequestParser.validateName(" "))
                .isInstanceOf(ParamRuleException.class)
                .extracting(ex -> ((ParamRuleException) ex).getError())
                .isEqualTo(ParamError.PARAM_NAME_REQUIRED);
        assertThatThrownBy(() -> ParamRequestParser.validateName("n".repeat(129)))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ApiErrorCode.COMMON_INVALID_PARAM);
        assertThatThrownBy(() -> ParamRequestParser.validateValue(""))
                .isInstanceOf(ParamRuleException.class)
                .extracting(ex -> ((ParamRuleException) ex).getError())
                .isEqualTo(ParamError.PARAM_VALUE_REQUIRED);
        assertThatThrownBy(() -> ParamRequestParser.validateValue("v".repeat(2001)))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ApiErrorCode.COMMON_INVALID_PARAM);
        assertThatThrownBy(() -> ParamRequestParser.validateCode(" "))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ApiErrorCode.COMMON_INVALID_PARAM);
        assertThatThrownBy(() -> ParamRequestParser.validateCode("c".repeat(101)))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ApiErrorCode.COMMON_INVALID_PARAM);
        assertThat(ParamRequestParser.normalizeRemark(null)).isEmpty();
        assertThat(ParamRequestParser.normalizeRemark("备注")).isEqualTo("备注");
    }

    @Test
    @Tag("AC-CONFIG-02-03")
    void validateCodeUnchangedRejectsChangedCodeWith160010() {
        ParamRequestParser.validateCodeUnchanged("sys.upload.limit", null);
        ParamRequestParser.validateCodeUnchanged("sys.upload.limit", "sys.upload.limit");
        assertThatThrownBy(() -> ParamRequestParser.validateCodeUnchanged("sys.upload.limit", "sys.upload.limit.new"))
                .isInstanceOf(ParamRuleException.class)
                .extracting(ex -> ((ParamRuleException) ex).getError())
                .isEqualTo(ParamError.PARAM_CODE_IMMUTABLE);
    }

    @Test
    @Tag("AC-CONFIG-02-01")
    void normalizeFiltersTreatBlankAsAbsentAndRejectOverLength() {
        assertThat(ParamRequestParser.normalizeParamName("   ")).isNull();
        assertThat(ParamRequestParser.normalizeParamCode("")).isNull();
        assertThat(ParamRequestParser.normalizeParamName("上传限制")).isEqualTo("上传限制");
        assertThat(ParamRequestParser.normalizeParamCode("sys.upload.limit")).isEqualTo("sys.upload.limit");
        assertThatThrownBy(() -> ParamRequestParser.normalizeParamName("n".repeat(129)))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ApiErrorCode.COMMON_INVALID_PARAM);
        assertThatThrownBy(() -> ParamRequestParser.normalizeParamCode("c".repeat(101)))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ApiErrorCode.COMMON_INVALID_PARAM);
        assertThat(ParamRequestParser.parseOptionalStatusFilter("DISABLED")).isEqualTo(ParamEnableStatus.DISABLED);
        assertThat(ParamRequestParser.parseOptionalStatusFilter(" ")).isNull();
        assertThatThrownBy(() -> ParamRequestParser.parseOptionalStatusFilter("PAUSED"))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ApiErrorCode.COMMON_INVALID_PARAM);
    }

    @Test
    @Tag("AC-CONFIG-02-05")
    void parseIdAndVersionRejectInvalidFormats() {
        assertThat(ParamRequestParser.parseParamId("12")).isEqualTo(12L);
        assertThat(ParamRequestParser.requireVersion(0)).isZero();
        assertThat(ParamRequestParser.parseVersionText("3")).isEqualTo(3);
        assertThatThrownBy(() -> ParamRequestParser.parseParamId("abc"))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ApiErrorCode.COMMON_INVALID_PARAM);
        assertThatThrownBy(() -> ParamRequestParser.parseParamId("0"))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> ParamRequestParser.requireVersion(null))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ApiErrorCode.COMMON_INVALID_PARAM);
        assertThatThrownBy(() -> ParamRequestParser.parseVersionText("-1"))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ApiErrorCode.COMMON_INVALID_PARAM);
    }
}
