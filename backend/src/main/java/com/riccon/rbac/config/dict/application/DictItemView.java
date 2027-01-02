package com.riccon.rbac.config.dict.application;

/**
 * 字典项视图（接口出参 DTO）：包含所属类型、值、标签、显示顺序、状态与乐观锁版本号。
 */
public record DictItemView(
        String dictItemId,
        String dictTypeId,
        String itemValue,
        String itemLabel,
        int displayOrder,
        String enableStatus,
        int version) {
}
