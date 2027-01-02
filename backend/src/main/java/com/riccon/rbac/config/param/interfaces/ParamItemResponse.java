package com.riccon.rbac.config.param.interfaces;

/**
 * 参数项响应（ParamItem）。
 */
public record ParamItemResponse(
        String paramId,
        String paramCode,
        String paramName,
        String paramValue,
        String enableStatus,
        String remark,
        int version) {
}
