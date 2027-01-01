package com.riccon.rbac.role.application;

import java.util.List;

/**
 * 当前用户合并后数据范围出参视图。
 *
 * @param all 是否为全部数据范围
 * @param includeSelf 是否包含归属当前用户的数据
 * @param deptIds 允许的归属部门标识集合（升序去重）
 */
public record CurrentDataScopeView(boolean all, boolean includeSelf, List<String> deptIds) {

    public CurrentDataScopeView {
        deptIds = deptIds == null ? List.of() : List.copyOf(deptIds);
    }
}
