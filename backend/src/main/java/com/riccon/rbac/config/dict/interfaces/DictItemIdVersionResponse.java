package com.riccon.rbac.config.dict.interfaces;

/**
 * 字典项新增/编辑响应（API-RBAC-006 DictItemIdVersion）。
 */
public record DictItemIdVersionResponse(String dictItemId, int version) {
}
