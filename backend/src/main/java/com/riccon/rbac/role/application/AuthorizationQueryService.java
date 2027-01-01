package com.riccon.rbac.role.application;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.LongFunction;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riccon.rbac.dept.api.DeptQueryApi;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;
import com.riccon.rbac.role.api.PermissionCheckService;
import com.riccon.rbac.role.application.permission.PermissionEvaluationService;
import com.riccon.rbac.role.application.permission.PermissionSnapshot;
import com.riccon.rbac.role.domain.DataScopeEvaluator;
import com.riccon.rbac.role.domain.DataScopeType;
import com.riccon.rbac.role.domain.EffectiveDataScope;
import com.riccon.rbac.role.domain.Role;
import com.riccon.rbac.role.domain.RoleEnableStatus;
import com.riccon.rbac.role.domain.RoleRepository;
import com.riccon.rbac.user.api.UserAccessInfo;
import com.riccon.rbac.user.api.UserQueryApi;

/**
 * 当前用户授权查询应用服务：编排 API-RBAC-003-09 至 13 权限集合、数据范围计算/判定、权限校验与可见菜单树。
 */
@Service
public class AuthorizationQueryService {

    private final PermissionEvaluationService permissionEvaluationService;
    private final PermissionCheckService permissionCheckService;
    private final UserQueryApi userQueryApi;
    private final RoleRepository roleRepository;
    private final DeptQueryApi deptQueryApi;

    public AuthorizationQueryService(
            PermissionEvaluationService permissionEvaluationService,
            PermissionCheckService permissionCheckService,
            UserQueryApi userQueryApi,
            RoleRepository roleRepository,
            DeptQueryApi deptQueryApi) {
        this.permissionEvaluationService = permissionEvaluationService;
        this.permissionCheckService = permissionCheckService;
        this.userQueryApi = userQueryApi;
        this.roleRepository = roleRepository;
        this.deptQueryApi = deptQueryApi;
    }

    /**
     * 查询当前用户生效权限标识集合（只读事务）。
     *
     * @param userId 认证上下文用户标识
     * @return 生效权限标识集合视图
     */
    @Transactional(readOnly = true)
    public CurrentPermissionsView getCurrentPermissions(long userId) {
        PermissionSnapshot snapshot = permissionEvaluationService.evaluate(userId);
        return new CurrentPermissionsView(snapshot.permissionCodes());
    }

    /**
     * 实时计算当前用户合并后的数据范围（只读事务）。
     *
     * @param userId 认证上下文用户标识
     * @return 数据范围视图
     */
    @Transactional(readOnly = true)
    public CurrentDataScopeView getCurrentDataScope(long userId) {
        EffectiveDataScope scope = resolveDataScope(userId);
        return new CurrentDataScopeView(
                scope.all(), scope.includeSelf(), scope.deptIds().stream().map(String::valueOf).toList());
    }

    /**
     * 按数据归属部门与归属用户判定当前用户数据范围（只读事务）。
     *
     * @param userId 认证上下文用户标识
     * @param ownerDeptIdText 数据归属部门标识文本
     * @param ownerUserIdText 数据归属用户标识文本
     * @return 判定结果视图
     */
    @Transactional(readOnly = true)
    public DataScopeCheckView checkDataScope(long userId, String ownerDeptIdText, String ownerUserIdText) {
        String ownerDeptId = AuthorizationRequestParser.parseOwnerId(ownerDeptIdText);
        String ownerUserId = AuthorizationRequestParser.parseOwnerId(ownerUserIdText);
        EffectiveDataScope scope = resolveDataScope(userId);
        return new DataScopeCheckView(DataScopeEvaluator.allows(scope, userId, ownerDeptId, ownerUserId));
    }

    /**
     * 按权限标识实时校验当前用户权限；无权限抛出 100003，不返回业务数据。
     *
     * @param userId 认证上下文用户标识
     * @param permissionCodeText 待校验权限标识
     * @return 允许结果视图
     */
    @Transactional(readOnly = true)
    public PermissionCheckView checkPermission(long userId, String permissionCodeText) {
        String permissionCode = AuthorizationRequestParser.parsePermissionCode(permissionCodeText);
        if (!permissionCheckService.hasPermission(userId, permissionCode)) {
            throw new BusinessException(ApiErrorCode.COMMON_FORBIDDEN);
        }
        return new PermissionCheckView(permissionCode, true);
    }

    /**
     * 查询当前用户可见且生效的菜单与按钮树（只读事务）。
     *
     * @param userId 认证上下文用户标识
     * @return 可见菜单树视图
     */
    @Transactional(readOnly = true)
    public CurrentMenusView getCurrentMenus(long userId) {
        PermissionSnapshot snapshot = permissionEvaluationService.evaluate(userId);
        return MenuTreeAssembler.build(snapshot.menuNodes(), snapshot.builtin(), snapshot.permissionCodes());
    }

    private EffectiveDataScope resolveDataScope(long userId) {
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
        AtomicReference<List<Long>> subtreeCache = new AtomicReference<>();
        LongFunction<List<Long>> subtreeProvider = deptId -> {
            List<Long> cached = subtreeCache.get();
            if (cached == null) {
                cached = deptQueryApi.listSelfAndDescendantIds(deptId);
                subtreeCache.set(cached);
            }
            return cached;
        };
        return DataScopeEvaluator.merge(roles, access.deptId(), subtreeProvider, customDepts);
    }
}
