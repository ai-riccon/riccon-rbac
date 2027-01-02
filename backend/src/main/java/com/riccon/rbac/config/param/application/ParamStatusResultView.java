package com.riccon.rbac.config.param.application;

/**
 * 参数启停结果视图：参数标识、更新后的状态与乐观锁版本号。
 */
public record ParamStatusResultView(String paramId, String enableStatus, int version) {
}
