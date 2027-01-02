package com.riccon.rbac.config.param.interfaces;

/**
 * 编辑参数请求体（API-RBAC-006-14）：paramCode 只读，传入不同值返回 160010。
 */
public record UpdateParamRequest(
        String paramCode,
        String paramName,
        String paramValue,
        String remark,
        Integer version) {
}
