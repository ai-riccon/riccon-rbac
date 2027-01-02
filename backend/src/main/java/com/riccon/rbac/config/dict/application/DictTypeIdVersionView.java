package com.riccon.rbac.config.dict.application;

/**
 * 字典类型新增/编辑结果视图：类型标识与更新后的乐观锁版本号。
 */
public record DictTypeIdVersionView(String dictTypeId, int version) {
}
