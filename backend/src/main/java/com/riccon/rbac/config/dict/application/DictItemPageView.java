package com.riccon.rbac.config.dict.application;

import java.util.List;

/**
 * 字典项分页视图：命中筛选条件的总数与当前页字典项列表。
 */
public record DictItemPageView(long total, List<DictItemView> list) {
}
