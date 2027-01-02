package com.riccon.rbac.config.dict.domain;

import java.time.LocalDateTime;

/**
 * 字典类型领域值对象：表达 config_dict_type 一行业务语义，包含全局唯一且不可修改的编码与状态版本。
 */
public record DictType(
        long id,
        String dictCode,
        String dictName,
        DictEnableStatus enableStatus,
        String remark,
        int version,
        LocalDateTime createTime) {
}
