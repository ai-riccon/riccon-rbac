package com.riccon.rbac.role.domain;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 角色仓储接口：定义 MOD-ROLE 对 role_info、role_menu、role_data_scope_dept 的读写契约。
 */
public interface RoleRepository {

    long countActive(String roleName, String roleCode, RoleEnableStatus enableStatus);

    List<Role> findActivePage(
            String roleName, String roleCode, RoleEnableStatus enableStatus, int offset, int limit);

    Optional<Role> findActiveById(long roleId);

    List<Role> findActiveByIds(Collection<Long> roleIds);

    boolean existsActiveByName(String roleName, Long excludeRoleId);

    boolean existsActiveByCode(String roleCode, Long excludeRoleId);

    long insert(Role role);

    boolean updateInfo(
            long roleId, int expectedVersion, String roleName, String remark, LocalDateTime updateTime);

    boolean updateStatus(
            long roleId, int expectedVersion, RoleEnableStatus enableStatus, LocalDateTime updateTime);

    boolean updateDataScope(
            long roleId, int expectedVersion, DataScopeType dataScopeType, LocalDateTime updateTime);

    boolean updateVersion(long roleId, int expectedVersion, LocalDateTime updateTime);

    boolean logicalDelete(long roleId, int expectedVersion, LocalDateTime updateTime);

    Map<Long, List<Long>> findCustomDeptIdsByRoleIds(Collection<Long> roleIds);

    List<Long> findCustomDeptIdsByRoleId(long roleId);

    void replaceRoleMenus(long roleId, Collection<Long> menuIds, LocalDateTime updateTime);

    List<Long> findMenuIdsByRoleId(long roleId);

    Map<Long, List<Long>> findMenuIdsByRoleIds(Collection<Long> roleIds);

    int cleanupRoleMenusByMenuId(long menuId, LocalDateTime updateTime);

    void replaceDataScopeDepts(long roleId, Collection<Long> deptIds, LocalDateTime updateTime);
}
