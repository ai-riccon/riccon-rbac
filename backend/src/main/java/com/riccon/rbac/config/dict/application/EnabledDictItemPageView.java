package com.riccon.rbac.config.dict.application;

import java.util.List;

/**
 * 按字典类型编码读取的启用字典项分页视图：启用项总数与列表，类型停用或不存在时为空。
 */
public record EnabledDictItemPageView(long total, List<EnabledDictItemView> list) {
}
