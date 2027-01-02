package com.riccon.rbac.config.dict.application;

import java.util.List;

/**
 * 字典类型分页视图：匹配总数与当前页字典类型列表。
 */
public record DictTypePageView(long total, List<DictTypeView> list) {
}
