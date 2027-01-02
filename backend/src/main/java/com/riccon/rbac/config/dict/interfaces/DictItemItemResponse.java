package com.riccon.rbac.config.dict.interfaces;

/**
 * 字典项响应（API-RBAC-006 DictItemItem）。
 */
public record DictItemItemResponse(
        String dictItemId,
        String dictTypeId,
        String itemValue,
        String itemLabel,
        int displayOrder,
        String enableStatus,
        int version) {
}
