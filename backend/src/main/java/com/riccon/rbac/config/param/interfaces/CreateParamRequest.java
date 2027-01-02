package com.riccon.rbac.config.param.interfaces;

/**
 * 新增参数请求体（API-RBAC-006-13）。
 */
public record CreateParamRequest(
        String paramCode,
        String paramName,
        String paramValue,
        String enableStatus,
        String remark) {
}
