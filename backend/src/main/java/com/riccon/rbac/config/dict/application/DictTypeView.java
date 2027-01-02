package com.riccon.rbac.config.dict.application;

/**
 * 字典类型视图（接口出参 DTO）：包含编码、名称、状态、备注与乐观锁版本号。
 */
public record DictTypeView(
        String dictTypeId,
        String dictCode,
        String dictName,
        String enableStatus,
        String remark,
        int version) {
}
