package com.riccon.rbac.config.dict.domain;

import java.time.LocalDateTime;

/**
 * 字典项领域值对象：表达 config_dict_item 一行，归属字典类型且在类型内值与显示顺序受约束。
 */
public record DictItem(
        long id,
        long dictTypeId,
        String itemValue,
        String itemLabel,
        int displayOrder,
        DictEnableStatus enableStatus,
        int version,
        LocalDateTime createTime) {
}
