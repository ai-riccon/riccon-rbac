package com.riccon.rbac.config.dict.interfaces;

/**
 * 编辑字典项请求体（API-RBAC-006-08 UpdateDictItemRequest）。
 */
public record UpdateDictItemRequest(
        String itemValue,
        String itemLabel,
        Integer displayOrder,
        String enableStatus,
        Integer version) {
}
