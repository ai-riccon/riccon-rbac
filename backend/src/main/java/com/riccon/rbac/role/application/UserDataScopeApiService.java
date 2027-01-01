package com.riccon.rbac.role.application;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riccon.rbac.dept.api.DeptQueryApi;
import com.riccon.rbac.role.api.DataScopeApi;
import com.riccon.rbac.role.api.EffectiveDataScopeInfo;
import com.riccon.rbac.role.domain.DataScopeEvaluator;
import com.riccon.rbac.role.domain.DataScopeType;
import com.riccon.rbac.role.domain.EffectiveDataScope;
import com.riccon.rbac.role.domain.Role;
import com.riccon.rbac.role.domain.RoleEnableStatus;
import com.riccon.rbac.role.domain.RoleRepository;
import com.riccon.rbac.user.api.UserAccessInfo;
import com.riccon.rbac.user.api.UserQueryApi;

/**
 * IF-ROLE-10/IF-ROLE-11 实现：实时读取用户启用角色并复用既有数据范围合并与判定领域规则。
 */
@Service
public class UserDataScopeApiService implements DataScopeApi {

    private final UserQueryApi userQueryApi;
    private final RoleRepository roleRepository;
    private final DeptQueryApi deptQueryApi;

    public UserDataScopeApiService(
            UserQueryApi userQueryApi, RoleRepository roleRepository, DeptQueryApi deptQueryApi) {
        this.userQueryApi = userQueryApi;
        this.roleRepository = roleRepository;
        this.deptQueryApi = deptQueryApi;
    }

    @Override
    @Transactional(readOnly = true)
    public EffectiveDataScopeInfo resolveDataScope(long userId) {
        EffectiveDataScope scope = resolve(userId);
        return new EffectiveDataScopeInfo(scope.all(), scope.includeSelf(), scope.deptIds());
    }

    @Override
    @Transactional(readOnly = true)
    public boolean allows(long userId, long ownerDeptId, long ownerUserId) {
        EffectiveDataScope scope = resolve(userId);
        String dept = ownerDeptId <= 0L ? "0" : String.valueOf(ownerDeptId);
        String owner = ownerUserId <= 0L ? "0" : String.valueOf(ownerUserId);
        return DataScopeEvaluator.allows(scope, userId, dept, owner);
    }

    private EffectiveDataScope resolve(long userId) {
        Optional<UserAccessInfo> accessOptional = userQueryApi.findAccessByUserId(userId);
        if (accessOptional.isEmpty() || !accessOptional.get().isEnabled()) {
            return EffectiveDataScope.empty();
        }
        UserAccessInfo access = accessOptional.get();
        if (access.roleIds() == null || access.roleIds().isEmpty()) {
            return EffectiveDataScope.empty();
        }
        List<Role> roles = roleRepository.findActiveByIds(access.roleIds());
        List<Long> customRoleIds = roles.stream()
                .filter(role -> role.enableStatus() == RoleEnableStatus.ENABLED)
                .filter(role -> role.dataScopeType() == DataScopeType.CUSTOM)
                .map(Role::id)
                .toList();
        Map<Long, List<Long>> customDepts = roleRepository.findCustomDeptIdsByRoleIds(customRoleIds);
        return DataScopeEvaluator.merge(
                roles,
                access.deptId(),
                deptId -> deptId <= 0L ? List.of() : deptQueryApi.listSelfAndDescendantIds(deptId),
                customDepts);
    }
}
