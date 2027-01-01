package com.riccon.rbac.role.application.permission;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riccon.rbac.menu.api.MenuQueryApi;
import com.riccon.rbac.role.api.PermissionCheckService;
import com.riccon.rbac.user.api.UserAccessInfo;
import com.riccon.rbac.user.api.UserQueryApi;

/**
 * IF-ROLE-12 实时权限求值最小实现：每次请求读取用户角色、生效角色与生效菜单节点，
 * 不缓存授权结果，任一依赖查询异常向上抛出由调用方默认拒绝。
 */
@Service
public class PermissionCheckServiceImpl implements PermissionCheckService {

    private static final int ROLE_ENABLED = 1;
    private static final int ROLE_BUILTIN = 1;

    private final UserQueryApi userQueryApi;
    private final MenuQueryApi menuQueryApi;
    private final PermissionQueryMapper permissionQueryMapper;

    public PermissionCheckServiceImpl(
            UserQueryApi userQueryApi,
            MenuQueryApi menuQueryApi,
            PermissionQueryMapper permissionQueryMapper) {
        this.userQueryApi = userQueryApi;
        this.menuQueryApi = menuQueryApi;
        this.permissionQueryMapper = permissionQueryMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasPermission(long userId, String permissionCode) {
        if (permissionCode == null || permissionCode.isBlank()) {
            return false;
        }
        Optional<UserAccessInfo> accessOptional = userQueryApi.findAccessByUserId(userId);
        if (accessOptional.isEmpty() || !accessOptional.get().isEnabled()) {
            return false;
        }
        Set<Long> roleIds = accessOptional.get().roleIds();
        if (roleIds == null || roleIds.isEmpty()) {
            return false;
        }
        List<Map<String, Object>> roles = permissionQueryMapper.selectRoles(roleIds);
        List<Long> enabledRoleIds = new ArrayList<>();
        if (roles != null) {
            for (Map<String, Object> role : roles) {
                if (asInt(read(role, "enableStatus")) != ROLE_ENABLED) {
                    continue;
                }
                if (asInt(read(role, "builtin")) == ROLE_BUILTIN) {
                    return true;
                }
                enabledRoleIds.add(asLong(read(role, "roleId")));
            }
        }
        if (enabledRoleIds.isEmpty()) {
            return false;
        }
        Set<Long> effectiveMenuIds = menuQueryApi.findEffectiveMenuIdsByPermissionCodes(List.of(permissionCode));
        if (effectiveMenuIds == null || effectiveMenuIds.isEmpty()) {
            return false;
        }
        return permissionQueryMapper.countRoleMenuLinks(enabledRoleIds, effectiveMenuIds) > 0;
    }

    private Object read(Map<String, Object> row, String expectedKey) {
        for (Map.Entry<String, Object> entry : row.entrySet()) {
            if (normalize(entry.getKey()).equals(normalize(expectedKey))) {
                return entry.getValue();
            }
        }
        return null;
    }

    private String normalize(String key) {
        return key == null ? "" : key.replace("_", "").toLowerCase();
    }

    private long asLong(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private int asInt(Object value) {
        return value instanceof Number number ? number.intValue() : 0;
    }
}
