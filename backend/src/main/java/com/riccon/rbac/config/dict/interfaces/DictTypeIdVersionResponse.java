package com.riccon.rbac.config.dict.interfaces;

/**
 * 字典类型新增/编辑响应（API-RBAC-006 DictTypeIdVersion）。
 */
public record DictTypeIdVersionResponse(String dictTypeId, int version) {
}
