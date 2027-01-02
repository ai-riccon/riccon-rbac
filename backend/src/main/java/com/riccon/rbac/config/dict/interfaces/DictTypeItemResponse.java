package com.riccon.rbac.config.dict.interfaces;

/**
 * 字典类型项响应（API-RBAC-006 DictTypeItem）。
 */
public record DictTypeItemResponse(
        String dictTypeId,
        String dictCode,
        String dictName,
        String enableStatus,
        String remark,
        int version) {
}
