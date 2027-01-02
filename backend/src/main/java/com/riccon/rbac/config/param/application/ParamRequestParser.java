package com.riccon.rbac.config.param.application;

import java.util.Optional;
import java.util.regex.Pattern;

import com.riccon.rbac.config.param.domain.ParamEnableStatus;
import com.riccon.rbac.config.param.domain.ParamError;
import com.riccon.rbac.config.param.domain.ParamPolicy;
import com.riccon.rbac.config.param.domain.ParamRuleException;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * 参数接口参数解析与基础格式校验：格式/长度非法统一 100001，必填/状态/不可修改按业务错误码返回。
 */
public final class ParamRequestParser {

    public static final int MAX_PARAM_CODE_LENGTH = 100;
    public static final int MAX_PARAM_NAME_LENGTH = 128;
    public static final int MAX_PARAM_VALUE_LENGTH = 2000;
    public static final int MAX_REMARK_LENGTH = 500;
    public static final int MAX_PAGE_SIZE = 200;
    public static final long MAX_PAGE_OFFSET = 10000L;
    private static final Pattern ID_PATTERN = Pattern.compile("^[1-9][0-9]*$");
    private static final Pattern VERSION_TEXT_PATTERN = Pattern.compile("^[0-9]+$");

    private ParamRequestParser() {
    }

    public static long parseParamId(String paramIdText) {
        if (paramIdText == null || !ID_PATTERN.matcher(paramIdText).matches()) {
            throw invalidParam();
        }
        try {
            return Long.parseLong(paramIdText);
        } catch (NumberFormatException exception) {
            throw invalidParam();
        }
    }

    public static int requireVersion(Integer version) {
        if (version == null || version < 0) {
            throw invalidParam();
        }
        return version;
    }

    public static int parseVersionText(String versionText) {
        if (versionText == null || !VERSION_TEXT_PATTERN.matcher(versionText).matches()) {
            throw invalidParam();
        }
        try {
            return Integer.parseInt(versionText);
        } catch (NumberFormatException exception) {
            throw invalidParam();
        }
    }

    public static int[] parsePaging(Integer pageNumValue, Integer pageSizeValue) {
        int pageNum = pageNumValue == null ? 1 : pageNumValue;
        int pageSize = pageSizeValue == null ? 20 : pageSizeValue;
        if (pageNum < 1 || pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
            throw invalidParam();
        }
        long offset = (long) (pageNum - 1) * pageSize;
        if (offset > MAX_PAGE_OFFSET) {
            throw invalidParam();
        }
        return new int[] {pageNum, pageSize, (int) offset};
    }

    public static String normalizeParamName(String value) {
        return normalizeFilter(value, MAX_PARAM_NAME_LENGTH);
    }

    public static String normalizeParamCode(String value) {
        return normalizeFilter(value, MAX_PARAM_CODE_LENGTH);
    }

    private static String normalizeFilter(String value, int maxLength) {
        if (value == null || value.isBlank()) {
            return null;
        }
        if (value.length() > maxLength) {
            throw invalidParam();
        }
        return value;
    }

    public static ParamEnableStatus parseOptionalStatusFilter(String statusText) {
        if (statusText == null || statusText.isBlank()) {
            return null;
        }
        Optional<ParamEnableStatus> parsed = ParamEnableStatus.parseLabel(statusText);
        if (parsed.isEmpty()) {
            throw invalidParam();
        }
        return parsed.get();
    }

    public static ParamEnableStatus parseCreateStatus(String statusText) {
        if (statusText == null) {
            return ParamEnableStatus.ENABLED;
        }
        return parseBusinessStatus(statusText);
    }

    public static ParamEnableStatus parseRequiredStatus(String statusText) {
        if (statusText == null) {
            throw invalidParam();
        }
        return parseBusinessStatus(statusText);
    }

    private static ParamEnableStatus parseBusinessStatus(String statusText) {
        Optional<ParamEnableStatus> parsed = ParamEnableStatus.parseLabel(statusText);
        if (parsed.isEmpty()) {
            throw new ParamRuleException(ParamError.CONFIG_STATUS_INVALID);
        }
        return parsed.get();
    }

    public static void validateCode(String paramCode) {
        if (paramCode == null || paramCode.isBlank() || paramCode.length() > MAX_PARAM_CODE_LENGTH) {
            throw invalidParam();
        }
    }

    public static void validateOptionalCodeLength(String paramCode) {
        if (paramCode != null && paramCode.length() > MAX_PARAM_CODE_LENGTH) {
            throw invalidParam();
        }
    }

    public static void validateName(String paramName) {
        ParamPolicy.requireName(paramName);
        if (paramName.length() > MAX_PARAM_NAME_LENGTH) {
            throw invalidParam();
        }
    }

    public static void validateValue(String paramValue) {
        ParamPolicy.requireValue(paramValue);
        if (paramValue.length() > MAX_PARAM_VALUE_LENGTH) {
            throw invalidParam();
        }
    }

    public static void validateCodeUnchanged(String existingCode, String requestedCode) {
        ParamPolicy.validateCodeUnchanged(existingCode, requestedCode);
    }

    public static String normalizeRemark(String remark) {
        if (remark == null) {
            return "";
        }
        if (remark.length() > MAX_REMARK_LENGTH) {
            throw invalidParam();
        }
        return remark;
    }

    private static BusinessException invalidParam() {
        return new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
    }
}
