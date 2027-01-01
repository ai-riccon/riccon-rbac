package com.riccon.rbac.role.domain;

import java.util.List;
import java.util.Objects;

/**
 * 用户合并后的数据范围值对象：全部标记、仅本人包含标记与去重升序的允许部门标识集合。
 *
 * @param all 数据范围是否为全部
 * @param includeSelf 是否允许归属用户为当前用户的数据
 * @param deptIds 允许的归属部门标识集合（去重、仅正数、升序）
 */
public record EffectiveDataScope(boolean all, boolean includeSelf, List<Long> deptIds) {

    public EffectiveDataScope {
        if (deptIds == null) {
            deptIds = List.of();
        } else {
            deptIds = deptIds.stream()
                    .filter(Objects::nonNull)
                    .filter(deptId -> deptId > 0L)
                    .distinct()
                    .sorted()
                    .toList();
        }
    }

    /**
     * 全部数据范围：all=true、includeSelf=true、deptIds 为空数组。
     *
     * @return 全部数据范围值对象
     */
    public static EffectiveDataScope full() {
        return new EffectiveDataScope(true, true, List.of());
    }

    /**
     * 空数据范围：无启用角色时的默认拒绝结果。
     *
     * @return 空数据范围值对象
     */
    public static EffectiveDataScope empty() {
        return new EffectiveDataScope(false, false, List.of());
    }
}
