package com.riccon.rbac.config.dict.application;

/**
 * 按字典类型编码读取的启用字典项视图：仅返回业务读取所需字段。
 */
public record EnabledDictItemView(String itemValue, String itemLabel, int displayOrder) {
}
