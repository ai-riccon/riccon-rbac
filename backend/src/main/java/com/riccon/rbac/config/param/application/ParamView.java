package com.riccon.rbac.config.param.application;

/**
 * 参数项应用视图：接口返回参数编码、名称、参数值、状态、备注与版本。
 */
public record ParamView(
        String paramId,
        String paramCode,
        String paramName,
        String paramValue,
        String enableStatus,
        String remark,
        int version) {
}
