package com.riccon.rbac.config.dict.interfaces;

import java.util.List;

/**
 * 按字典类型编码读取启用字典项响应（API-RBAC-006 EnabledDictItemPage）。
 */
public record EnabledDictItemPageResponse(long total, List<EnabledDictItemResponse> list) {
}
