package com.riccon.rbac.role.application;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riccon.rbac.role.api.BuiltinRoleInfo;
import com.riccon.rbac.role.api.RoleAssignmentApi;
import com.riccon.rbac.role.api.RoleAssignmentInfo;
import com.riccon.rbac.role.domain.DataScopeType;
import com.riccon.rbac.role.domain.Role;
import com.riccon.rbac.role.domain.RoleEnableStatus;
import com.riccon.rbac.role.domain.RoleRepository;

/**
 * IF-ROLE-16/IF-ROLE-17 实现：复用既有角色仓储查询未删除角色与幂等确保内置超级管理员角色。
 */
@Service
public class RoleAssignmentApiService implements RoleAssignmentApi {

    static final String BUILTIN_ROLE_NAME = "超级管理员";
    static final String BUILTIN_ROLE_CODE = "SUPER_ADMIN";
    private static final int SCAN_LIMIT = 1000;

    private final RoleRepository roleRepository;
    private final Clock clock;

    public RoleAssignmentApiService(RoleRepository roleRepository, Clock clock) {
        this.roleRepository = roleRepository;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, RoleAssignmentInfo> findActiveRoles(Collection<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return Map.of();
        }
        List<Long> distinct = new ArrayList<>(new LinkedHashSet<>(roleIds));
        distinct.removeIf(id -> id == null || id <= 0L);
        if (distinct.isEmpty()) {
            return Map.of();
        }
        Map<Long, RoleAssignmentInfo> result = new LinkedHashMap<>();
        for (Role role : roleRepository.findActiveByIds(distinct)) {
            result.put(role.id(), new RoleAssignmentInfo(
                    role.id(), role.roleName(), role.roleCode(), role.enableStatus().label(), role.builtin()));
        }
        return result;
    }

    @Override
    @Transactional
    public BuiltinRoleInfo ensureBuiltinRole() {
        List<Role> active = roleRepository.findActivePage(null, null, null, 0, SCAN_LIMIT);
        List<Role> builtins = active == null
                ? List.of()
                : active.stream().filter(role -> role != null && role.builtin()).toList();
        if (builtins.size() > 1) {
            throw new IllegalStateException("存在多条未删除内置角色，初始化失败关闭");
        }
        if (builtins.size() == 1) {
            Role existing = builtins.get(0);
            validateFixedAttributes(existing);
            return new BuiltinRoleInfo(
                    existing.id(), existing.roleName(), existing.roleCode(), existing.version(), false);
        }
        if (roleRepository.existsActiveByName(BUILTIN_ROLE_NAME, null)) {
            throw new IllegalStateException("内置角色名称已被其他未删除角色占用");
        }
        if (roleRepository.existsActiveByCode(BUILTIN_ROLE_CODE, null)) {
            throw new IllegalStateException("内置角色编码已被其他未删除角色占用");
        }
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.MILLIS);
        Role draft = new Role(
                0L, BUILTIN_ROLE_NAME, BUILTIN_ROLE_CODE, RoleEnableStatus.ENABLED,
                DataScopeType.ALL, "", true, 0, now);
        long roleId;
        try {
            roleId = roleRepository.insert(draft);
        } catch (DuplicateKeyException exception) {
            throw new IllegalStateException("内置角色创建遇到唯一键冲突，失败关闭", exception);
        }
        return new BuiltinRoleInfo(roleId, BUILTIN_ROLE_NAME, BUILTIN_ROLE_CODE, 0, true);
    }

    private void validateFixedAttributes(Role role) {
        boolean valid = BUILTIN_ROLE_NAME.equals(role.roleName())
                && BUILTIN_ROLE_CODE.equals(role.roleCode())
                && role.enableStatus() == RoleEnableStatus.ENABLED
                && role.dataScopeType() == DataScopeType.ALL
                && role.builtin()
                && (role.remark() == null || role.remark().isEmpty());
        if (!valid) {
            throw new IllegalStateException("已存在内置超级管理员角色不符合固定属性，初始化失败关闭");
        }
    }
}
