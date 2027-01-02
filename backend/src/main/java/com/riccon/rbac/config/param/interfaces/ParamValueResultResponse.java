package com.riccon.rbac.config.param.interfaces;

/**
 * 按参数编码读取响应（ParamValueResult）：仅启用参数返回参数值。
 */
public record ParamValueResultResponse(String paramCode, String paramName, String paramValue) {
}
