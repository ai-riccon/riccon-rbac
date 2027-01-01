package com.riccon.rbac.menu.application;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riccon.rbac.menu.api.MenuQueryApi;
import com.riccon.rbac.menu.infra.MenuEffectiveQueryMapper;

/**
 * IF-MENU-06 菜单节点自身及全部祖先启用状态最小实现，实时查询数据库不缓存授权结果。
 */
@Service
public class EffectiveMenuQueryService implements MenuQueryApi {

    private static final long ROOT_PARENT_ID = 0L;
    private static final int MAX_DEPTH = 128;
    private static final int ENABLED_STATUS = 1;

    private final MenuEffectiveQueryMapper menuEffectiveQueryMapper;

    public EffectiveMenuQueryService(MenuEffectiveQueryMapper menuEffectiveQueryMapper) {
        this.menuEffectiveQueryMapper = menuEffectiveQueryMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isEffective(long menuId) {
        return isEffective(menuId, loadNodes());
    }

    @Override
    @Transactional(readOnly = true)
    public Set<Long> findEffectiveMenuIdsByPermissionCodes(Collection<String> permissionCodes) {
        if (permissionCodes == null || permissionCodes.isEmpty()) {
            return Set.of();
        }
        Set<String> codeSet = new HashSet<>(permissionCodes);
        Map<Long, NodeData> nodes = loadNodes();
        Set<Long> result = new LinkedHashSet<>();
        for (NodeData node : nodes.values()) {
            if (node.permissionCode() != null
                    && codeSet.contains(node.permissionCode())
                    && isEffective(node.id(), nodes)) {
                result.add(node.id());
            }
        }
        return result;
    }

    private Map<Long, NodeData> loadNodes() {
        List<Map<String, Object>> rows = menuEffectiveQueryMapper.selectAllNodes();
        Map<Long, NodeData> nodes = new HashMap<>();
        if (rows == null) {
            return nodes;
        }
        for (Map<String, Object> row : rows) {
            long id = asLong(read(row, "id"));
            NodeData node = new NodeData(
                    id,
                    asLong(read(row, "parentId")),
                    asString(read(row, "permissionCode")),
                    asInt(read(row, "enableStatus")) == ENABLED_STATUS);
            nodes.put(id, node);
        }
        return nodes;
    }

    private boolean isEffective(long menuId, Map<Long, NodeData> nodes) {
        long currentId = menuId;
        Set<Long> visited = new HashSet<>();
        for (int depth = 0; depth < MAX_DEPTH; depth++) {
            if (currentId == ROOT_PARENT_ID) {
                return depth > 0;
            }
            if (!visited.add(currentId)) {
                return false;
            }
            NodeData node = nodes.get(currentId);
            if (node == null || !node.enabled()) {
                return false;
            }
            currentId = node.parentId();
        }
        return false;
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

    private String asString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private record NodeData(long id, long parentId, String permissionCode, boolean enabled) {
    }
}
