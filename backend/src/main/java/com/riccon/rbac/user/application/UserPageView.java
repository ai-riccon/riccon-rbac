package com.riccon.rbac.user.application;

import java.util.List;

/**
 * 用户分页视图。
 */
public record UserPageView(long total, List<UserItemView> list) {

    public UserPageView {
        list = list == null ? List.of() : List.copyOf(list);
    }
}
