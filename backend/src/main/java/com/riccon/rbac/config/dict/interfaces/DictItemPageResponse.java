package com.riccon.rbac.config.dict.interfaces;

import java.util.List;

/**
 * 字典项分页响应（API-RBAC-006 DictItemPage，含全部状态）。
 */
public record DictItemPageResponse(long total, List<DictItemItemResponse> list) {
}
