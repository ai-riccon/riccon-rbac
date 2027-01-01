package com.riccon.rbac.role.interfaces;

import java.util.List;

/**
 * 当前用户数据范围响应体（API-RBAC-003-10）。
 */
public record CurrentDataScopeResponse(boolean all, boolean includeSelf, List<String> deptIds) {

    public CurrentDataScopeResponse {
        deptIds = deptIds == null ? List.of() : List.copyOf(deptIds);
    }
}
