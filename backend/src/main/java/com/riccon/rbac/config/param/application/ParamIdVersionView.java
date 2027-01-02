package com.riccon.rbac.config.param.application;

/**
 * 参数新增/编辑结果视图：参数标识与更新后的乐观锁版本号。
 */
public record ParamIdVersionView(String paramId, int version) {
}
