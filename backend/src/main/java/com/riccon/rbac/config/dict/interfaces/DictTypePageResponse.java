package com.riccon.rbac.config.dict.interfaces;

import java.util.List;

/**
 * 字典类型分页响应（API-RBAC-006 DictTypePage）。
 */
public record DictTypePageResponse(long total, List<DictTypeItemResponse> list) {
}
