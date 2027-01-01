package com.riccon.rbac.user.infra;

import java.time.LocalDateTime;

import org.springframework.stereotype.Repository;

import com.riccon.rbac.user.domain.UserInitMarkerRepository;

/**
 * 初始化标记仓储实现。
 */
@Repository
public class UserInitMarkerRepositoryImpl implements UserInitMarkerRepository {

    private final UserInitMarkerMapper mapper;

    public UserInitMarkerRepositoryImpl(UserInitMarkerMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public boolean existsByMarkerCode(String markerCode) {
        return markerCode != null && mapper.countByMarkerCode(markerCode) > 0;
    }

    @Override
    public void insert(String markerCode, LocalDateTime initializedTime) {
        mapper.insert(markerCode, initializedTime);
    }
}
