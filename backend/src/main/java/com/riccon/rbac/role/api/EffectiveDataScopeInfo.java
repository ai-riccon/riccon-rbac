package com.riccon.rbac.role.api;

import java.util.List;
import java.util.Objects;

/**
 * IF-ROLE-10 数据范围公开结果值对象：全部标记、仅本人包含标记与允许部门集合。
 */
public record EffectiveDataScopeInfo(boolean all, boolean includeSelf, List<Long> deptIds) {

    public EffectiveDataScopeInfo {
        deptIds = deptIds == null
                ? List.of()
                : deptIds.stream()
                        .filter(Objects::nonNull)
                        .filter(id -> id > 0L)
                        .distinct()
                        .sorted()
                        .toList();
    }
}
