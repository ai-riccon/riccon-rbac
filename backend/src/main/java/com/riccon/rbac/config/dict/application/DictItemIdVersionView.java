package com.riccon.rbac.config.dict.application;

/**
 * 字典项新增/编辑结果视图：字典项标识与更新后的乐观锁版本号。
 */
public record DictItemIdVersionView(String dictItemId, int version) {
}
