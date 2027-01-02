package com.riccon.rbac.config.dict.application;

import java.util.Optional;
import java.util.regex.Pattern;

import com.riccon.rbac.config.dict.domain.DictEnableStatus;
import com.riccon.rbac.config.dict.domain.DictError;
import com.riccon.rbac.config.dict.domain.DictPolicy;
import com.riccon.rbac.config.dict.domain.DictRuleException;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * 字典接口参数解析与基础格式校验助手：格式/长度非法统一抛出 100001，业务枚举/必填非法按契约返回 160008/160014 等。
 */
public final class DictRequestParser {

    public static final int MAX_TYPE_CODE_LENGTH = 64;
    public static final int MAX_TYPE_NAME_LENGTH = 128;
    public static final int MAX_REMARK_LENGTH = 500;
    public static final int MAX_ITEM_VALUE_LENGTH = 100;
    public static final int MAX_ITEM_LABEL_LENGTH = 128;
    public static final int MAX_PAGE_SIZE = 200;
    public static final long MAX_PAGE_OFFSET = 10000L;
    private static final Pattern ID_PATTERN = Pattern.compile("^[1-9][0-9]*$");
    private static final Pattern VERSION_TEXT_PATTERN = Pattern.compile("^[0-9]+$");

    private DictRequestParser() {
    }

    public static long parseTypeId(String dictTypeIdText) {
        return parsePositiveId(dictTypeIdText);
    }

    public static long parseItemId(String dictItemIdText) {
        return parsePositiveId(dictItemIdText);
    }

    private static long parsePositiveId(String text) {
        if (text == null || !ID_PATTERN.matcher(text).matches()) {
            throw invalidParam();
        }
        try {
            return Long.parseLong(text);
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

    public static String normalizeTypeFilter(String value, int maxLength) {
        if (value == null || value.isBlank()) {
            return null;
        }
        if (value.length() > maxLength) {
            throw invalidParam();
        }
        return value;
    }

    public static String normalizeItemLabel(String value) {
        if (value == null) {
            return null;
        }
        if (value.length() > MAX_ITEM_LABEL_LENGTH) {
            throw invalidParam();
        }
        return value.isBlank() ? null : value;
    }

    public static String normalizeItemValue(String value) {
        if (value == null) {
            return null;
        }
        if (value.length() > MAX_ITEM_VALUE_LENGTH) {
            throw invalidParam();
        }
        return value.isBlank() ? null : value;
    }

    public static DictEnableStatus parseOptionalStatusFilter(String statusText) {
        if (statusText == null || statusText.isBlank()) {
            return null;
        }
        Optional<DictEnableStatus> parsed = DictEnableStatus.parseLabel(statusText);
        if (parsed.isEmpty()) {
            throw invalidParam();
        }
        return parsed.get();
    }

    public static DictEnableStatus parseCreateStatus(String statusText) {
        if (statusText == null) {
            return DictEnableStatus.ENABLED;
        }
        return parseBusinessStatus(statusText);
    }

    public static DictEnableStatus parseRequiredStatus(String statusText) {
        if (statusText == null) {
            throw invalidParam();
        }
        return parseBusinessStatus(statusText);
    }

    private static DictEnableStatus parseBusinessStatus(String statusText) {
        Optional<DictEnableStatus> parsed = DictEnableStatus.parseLabel(statusText);
        if (parsed.isEmpty()) {
            throw new DictRuleException(DictError.CONFIG_STATUS_INVALID);
        }
        return parsed.get();
    }

    public static void validateTypeCode(String dictCode) {
        if (dictCode == null || dictCode.isBlank() || dictCode.length() > MAX_TYPE_CODE_LENGTH) {
            throw invalidParam();
        }
    }

    public static void validateTypeName(String dictName) {
        DictPolicy.requireTypeName(dictName);
        if (dictName.length() > MAX_TYPE_NAME_LENGTH) {
            throw invalidParam();
        }
    }

    public static void validateItemValue(String itemValue) {
        DictPolicy.requireItemValue(itemValue);
        if (itemValue.length() > MAX_ITEM_VALUE_LENGTH) {
            throw invalidParam();
        }
    }

    public static void validateItemLabel(String itemLabel) {
        DictPolicy.requireItemLabel(itemLabel);
        if (itemLabel.length() > MAX_ITEM_LABEL_LENGTH) {
            throw invalidParam();
        }
    }

    public static void validateDisplayOrder(Integer displayOrder) {
        if (displayOrder == null) {
            throw invalidParam();
        }
        DictPolicy.requirePositiveDisplayOrder(displayOrder);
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

    public static void validateTypeCodeNotBlank(String dictTypeCode) {
        if (dictTypeCode == null || dictTypeCode.isBlank() || dictTypeCode.length() > MAX_TYPE_CODE_LENGTH) {
            throw invalidParam();
        }
    }

    private static BusinessException invalidParam() {
        return new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
    }
}
