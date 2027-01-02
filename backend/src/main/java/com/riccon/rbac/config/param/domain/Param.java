package com.riccon.rbac.config.param.domain;

import java.time.LocalDateTime;

/**
 * 参数配置聚合根值对象：编码全局唯一且不可改，名称与参数值必填，停用后读取不返回值。
 */
public record Param(
        long id,
        String paramCode,
        String paramName,
        String paramValue,
        ParamEnableStatus enableStatus,
        String remark,
        int version,
        LocalDateTime createTime) {
}
