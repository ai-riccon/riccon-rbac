package com.riccon.rbac.config.param.application;

/**
 * 按参数编码读取结果视图：仅启用参数返回参数值。
 */
public record ParamValueView(String paramCode, String paramName, String paramValue) {
}
