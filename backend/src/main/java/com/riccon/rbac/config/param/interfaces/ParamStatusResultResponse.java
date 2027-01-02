package com.riccon.rbac.config.param.interfaces;

/**
 * 参数启停响应（ParamStatusResult）。
 */
public record ParamStatusResultResponse(String paramId, String enableStatus, int version) {
}
