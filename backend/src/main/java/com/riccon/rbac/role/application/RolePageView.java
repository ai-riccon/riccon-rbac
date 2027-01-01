package com.riccon.rbac.role.application;

import java.util.List;

/**
 * 角色分页视图。
 */
public record RolePageView(long total, List<RoleItemView> list) {

    public RolePageView {
        list = list == null ? List.of() : List.copyOf(list);
    }
}
