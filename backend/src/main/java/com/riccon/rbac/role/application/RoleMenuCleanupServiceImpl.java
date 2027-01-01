package com.riccon.rbac.role.application;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riccon.rbac.role.api.RoleMenuCleanupService;
import com.riccon.rbac.role.domain.RoleRepository;

/**
 * IF-ROLE-15 公开应用接口实现：在调用方本地事务内清理 role_menu 授权并递增受影响角色版本。
 */
@Service
public class RoleMenuCleanupServiceImpl implements RoleMenuCleanupService {

    private final RoleRepository roleRepository;
    private final Clock clock;

    public RoleMenuCleanupServiceImpl(RoleRepository roleRepository, Clock clock) {
        this.roleRepository = roleRepository;
        this.clock = clock;
    }

    /**
     * 清理指定菜单节点在全部角色上的有效授权，对受影响角色去重递增 role_info.version 并返回数量。
     *
     * @param menuId 菜单或按钮节点标识
     * @return 受影响角色数（去重）
     */
    @Override
    @Transactional
    public int cleanupMenuRoleAssignments(long menuId) {
        if (menuId <= 0L) {
            return 0;
        }
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.MILLIS);
        return roleRepository.cleanupRoleMenusByMenuId(menuId, now);
    }
}
