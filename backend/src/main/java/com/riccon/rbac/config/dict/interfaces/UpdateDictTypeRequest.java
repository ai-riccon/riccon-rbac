package com.riccon.rbac.config.dict.interfaces;

/**
 * 编辑字典类型请求体（API-RBAC-006-04 UpdateDictTypeRequest），dictCode 为只读字段。
 */
public record UpdateDictTypeRequest(
        String dictCode,
        String dictName,
        String enableStatus,
        String remark,
        Integer version) {
}
