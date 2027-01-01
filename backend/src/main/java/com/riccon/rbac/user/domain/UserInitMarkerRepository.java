package com.riccon.rbac.user.domain;

import java.time.LocalDateTime;

/**
 * 系统初始化一次性标记仓储接口：仅访问 user_init_marker。
 */
public interface UserInitMarkerRepository {

    boolean existsByMarkerCode(String markerCode);

    void insert(String markerCode, LocalDateTime initializedTime);
}
