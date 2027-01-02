package com.riccon.rbac.config.dict.domain;

/**
 * 字典领域业务规则：名称/值/标签必填、显示顺序正整数、类型编码不可修改与存在字典项不可删除类型。
 */
public final class DictPolicy {

    private DictPolicy() {
    }

    public static void requireTypeName(String dictName) {
        if (dictName == null || dictName.isBlank()) {
            throw new DictRuleException(DictError.DICT_TYPE_NAME_REQUIRED);
        }
    }

    public static void requireItemValue(String itemValue) {
        if (itemValue == null || itemValue.isBlank()) {
            throw new DictRuleException(DictError.DICT_ITEM_VALUE_REQUIRED);
        }
    }

    public static void requireItemLabel(String itemLabel) {
        if (itemLabel == null || itemLabel.isBlank()) {
            throw new DictRuleException(DictError.DICT_ITEM_LABEL_REQUIRED);
        }
    }

    public static void requirePositiveDisplayOrder(Integer displayOrder) {
        if (displayOrder == null || displayOrder <= 0) {
            throw new DictRuleException(DictError.DICT_ITEM_DISPLAY_ORDER_INVALID);
        }
    }

    public static void validateTypeCodeUnchanged(String existingCode, String requestedCode) {
        if (requestedCode != null && !requestedCode.equals(existingCode)) {
            throw new DictRuleException(DictError.DICT_TYPE_CODE_IMMUTABLE);
        }
    }

    public static void validateTypeHasNoItems(long activeItemCount) {
        if (activeItemCount > 0L) {
            throw new DictRuleException(DictError.DICT_TYPE_HAS_ITEMS);
        }
    }
}
