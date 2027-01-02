package com.riccon.rbac.config.dict.interfaces;

/**
 * 启用字典项响应（API-RBAC-006 EnabledDictItem）。
 */
public record EnabledDictItemResponse(String itemValue, String itemLabel, int displayOrder) {
}
