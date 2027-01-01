package com.riccon.rbac.role.infra;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.riccon.rbac.role.domain.DataScopeType;
import com.riccon.rbac.role.domain.Role;
import com.riccon.rbac.role.domain.RoleEnableStatus;
import com.riccon.rbac.role.domain.RoleRepository;

/**
 * 基于 MyBatis 的角色仓储实现：负责 PO/领域对象转换与关联表原子逻辑替换。
 */
@Repository
public class RoleRepositoryImpl implements RoleRepository {

    private static final int BATCH_SIZE = 500;

    private final RoleMapper roleMapper;
    private final RolePermissionMapper rolePermissionMapper;

    public RoleRepositoryImpl(RoleMapper roleMapper, RolePermissionMapper rolePermissionMapper) {
        this.roleMapper = roleMapper;
        this.rolePermissionMapper = rolePermissionMapper;
    }

    @Override
    public long countActive(String roleName, String roleCode, RoleEnableStatus enableStatus) {
        return roleMapper.countActive(roleName, roleCode, enableStatus == null ? null : enableStatus.code());
    }

    @Override
    public List<Role> findActivePage(
            String roleName, String roleCode, RoleEnableStatus enableStatus, int offset, int limit) {
        List<RoleRecord> records = roleMapper.selectActivePage(
                roleName, roleCode, enableStatus == null ? null : enableStatus.code(), offset, limit);
        List<Role> roles = new ArrayList<>();
        if (records == null) {
            return roles;
        }
        for (RoleRecord record : records) {
            roles.add(toDomain(record));
        }
        return roles;
    }

    @Override
    public Optional<Role> findActiveById(long roleId) {
        RoleRecord record = roleMapper.selectActiveById(roleId);
        return record == null ? Optional.empty() : Optional.of(toDomain(record));
    }

    @Override
    public List<Role> findActiveByIds(Collection<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return List.of();
        }
        List<Long> distinct = new ArrayList<>(new java.util.LinkedHashSet<>(roleIds));
        List<Role> roles = new ArrayList<>();
        for (int start = 0; start < distinct.size(); start += BATCH_SIZE) {
            List<Long> batch = distinct.subList(start, Math.min(start + BATCH_SIZE, distinct.size()));
            List<RoleRecord> records = roleMapper.selectActiveByIds(batch);
            if (records == null) {
                continue;
            }
            for (RoleRecord record : records) {
                roles.add(toDomain(record));
            }
        }
        return roles;
    }

    @Override
    public boolean existsActiveByName(String roleName, Long excludeRoleId) {
        return roleMapper.countActiveByName(roleName, excludeRoleId) > 0;
    }

    @Override
    public boolean existsActiveByCode(String roleCode, Long excludeRoleId) {
        return roleMapper.countActiveByCode(roleCode, excludeRoleId) > 0;
    }

    @Override
    public long insert(Role role) {
        RoleRecord record = new RoleRecord();
        record.setRoleName(role.roleName());
        record.setRoleCode(role.roleCode());
        record.setEnableStatus(role.enableStatus().code());
        record.setDataScopeType(role.dataScopeType().code());
        record.setRemark(role.remark());
        record.setBuiltin(role.builtin() ? 1 : 0);
        record.setCreateTime(role.createTime());
        record.setUpdateTime(role.createTime());
        roleMapper.insert(record);
        return record.getId() == null ? 0L : record.getId();
    }

    @Override
    public boolean updateInfo(
            long roleId, int expectedVersion, String roleName, String remark, LocalDateTime updateTime) {
        return roleMapper.updateInfo(roleId, expectedVersion, roleName, remark, updateTime) == 1;
    }

    @Override
    public boolean updateStatus(
            long roleId, int expectedVersion, RoleEnableStatus enableStatus, LocalDateTime updateTime) {
        return roleMapper.updateStatus(roleId, expectedVersion, enableStatus.code(), updateTime) == 1;
    }

    @Override
    public boolean updateDataScope(
            long roleId, int expectedVersion, DataScopeType dataScopeType, LocalDateTime updateTime) {
        return roleMapper.updateDataScope(roleId, expectedVersion, dataScopeType.code(), updateTime) == 1;
    }

    @Override
    public boolean updateVersion(long roleId, int expectedVersion, LocalDateTime updateTime) {
        return roleMapper.updateVersion(roleId, expectedVersion, updateTime) == 1;
    }

    @Override
    public boolean logicalDelete(long roleId, int expectedVersion, LocalDateTime updateTime) {
        return roleMapper.logicalDelete(roleId, expectedVersion, updateTime) == 1;
    }

    @Override
    public Map<Long, List<Long>> findCustomDeptIdsByRoleIds(Collection<Long> roleIds) {
        Map<Long, List<Long>> result = new LinkedHashMap<>();
        if (roleIds == null || roleIds.isEmpty()) {
            return result;
        }
        List<Long> distinct = new ArrayList<>(new java.util.LinkedHashSet<>(roleIds));
        for (int start = 0; start < distinct.size(); start += BATCH_SIZE) {
            List<Long> batch = distinct.subList(start, Math.min(start + BATCH_SIZE, distinct.size()));
            List<Map<String, Object>> rows = rolePermissionMapper.selectActiveDeptLinksByRoleIds(batch);
            if (rows == null) {
                continue;
            }
            for (Map<String, Object> row : rows) {
                long roleId = asLong(read(row, "roleId"));
                long deptId = asLong(read(row, "deptId"));
                if (roleId > 0L && deptId > 0L) {
                    result.computeIfAbsent(roleId, key -> new ArrayList<>()).add(deptId);
                }
            }
        }
        return result;
    }

    @Override
    public List<Long> findCustomDeptIdsByRoleId(long roleId) {
        List<Long> rows = rolePermissionMapper.selectActiveDeptIdsByRoleId(roleId);
        return rows == null ? List.of() : rows;
    }

    @Override
    public void replaceRoleMenus(long roleId, Collection<Long> menuIds, LocalDateTime updateTime) {
        rolePermissionMapper.logicalDeleteRoleMenusByRoleId(roleId, updateTime);
        if (menuIds == null || menuIds.isEmpty()) {
            return;
        }
        List<Long> distinct = new ArrayList<>(new java.util.LinkedHashSet<>(menuIds));
        for (int start = 0; start < distinct.size(); start += BATCH_SIZE) {
            rolePermissionMapper.insertRoleMenus(
                    roleId, distinct.subList(start, Math.min(start + BATCH_SIZE, distinct.size())), updateTime);
        }
    }

    @Override
    public List<Long> findMenuIdsByRoleId(long roleId) {
        List<Long> rows = rolePermissionMapper.selectActiveMenuIdsByRoleId(roleId);
        return rows == null ? List.of() : rows;
    }

    @Override
    public Map<Long, List<Long>> findMenuIdsByRoleIds(Collection<Long> roleIds) {
        Map<Long, List<Long>> result = new LinkedHashMap<>();
        if (roleIds == null || roleIds.isEmpty()) {
            return result;
        }
        List<Long> distinct = new ArrayList<>(new java.util.LinkedHashSet<>(roleIds));
        for (int start = 0; start < distinct.size(); start += BATCH_SIZE) {
            List<Long> batch = distinct.subList(start, Math.min(start + BATCH_SIZE, distinct.size()));
            List<Map<String, Object>> rows = rolePermissionMapper.selectActiveMenuLinksByRoleIds(batch);
            if (rows == null) {
                continue;
            }
            for (Map<String, Object> row : rows) {
                long roleId = asLong(read(row, "roleId"));
                long menuId = asLong(read(row, "menuId"));
                if (roleId > 0L && menuId > 0L) {
                    result.computeIfAbsent(roleId, key -> new ArrayList<>()).add(menuId);
                }
            }
        }
        return result;
    }

    @Override
    public int cleanupRoleMenusByMenuId(long menuId, LocalDateTime updateTime) {
        List<Long> affectedRoleIds = rolePermissionMapper.selectActiveRoleIdsByMenuId(menuId);
        rolePermissionMapper.logicalDeleteRoleMenusByMenuId(menuId, updateTime);
        if (affectedRoleIds == null || affectedRoleIds.isEmpty()) {
            return 0;
        }
        List<Long> distinct = new ArrayList<>(new java.util.LinkedHashSet<>(affectedRoleIds));
        for (int start = 0; start < distinct.size(); start += BATCH_SIZE) {
            List<Long> batch = distinct.subList(start, Math.min(start + BATCH_SIZE, distinct.size()));
            roleMapper.incrementVersionByIds(batch, updateTime);
        }
        return distinct.size();
    }

    @Override
    public void replaceDataScopeDepts(long roleId, Collection<Long> deptIds, LocalDateTime updateTime) {
        rolePermissionMapper.logicalDeleteDataScopeDeptsByRoleId(roleId, updateTime);
        if (deptIds == null || deptIds.isEmpty()) {
            return;
        }
        List<Long> distinct = new ArrayList<>(new java.util.LinkedHashSet<>(deptIds));
        for (int start = 0; start < distinct.size(); start += BATCH_SIZE) {
            rolePermissionMapper.insertDataScopeDepts(
                    roleId, distinct.subList(start, Math.min(start + BATCH_SIZE, distinct.size())), updateTime);
        }
    }

    private Role toDomain(RoleRecord record) {
        return new Role(
                record.getId() == null ? 0L : record.getId(),
                record.getRoleName() == null ? "" : record.getRoleName(),
                record.getRoleCode() == null ? "" : record.getRoleCode(),
                RoleEnableStatus.fromCode(record.getEnableStatus() == null ? 1 : record.getEnableStatus()),
                DataScopeType.fromCode(record.getDataScopeType() == null ? 4 : record.getDataScopeType()),
                record.getRemark() == null ? "" : record.getRemark(),
                record.getBuiltin() != null && record.getBuiltin() == 1,
                record.getVersion() == null ? 0 : record.getVersion(),
                record.getCreateTime());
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
}
