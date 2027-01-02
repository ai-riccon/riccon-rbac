package com.riccon.rbac.config.dict.interfaces;

/**
 * 新增字典类型请求体（API-RBAC-006-03 CreateDictTypeRequest）。
 */
public record CreateDictTypeRequest(
        String dictCode,
        String dictName,
        String enableStatus,
        String remark) {
}
