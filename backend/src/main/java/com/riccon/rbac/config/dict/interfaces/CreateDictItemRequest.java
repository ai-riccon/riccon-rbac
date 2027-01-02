package com.riccon.rbac.config.dict.interfaces;

/**
 * 新增字典项请求体（API-RBAC-006-07 CreateDictItemRequest）。
 */
public record CreateDictItemRequest(
        String itemValue,
        String itemLabel,
        Integer displayOrder,
        String enableStatus) {
}
