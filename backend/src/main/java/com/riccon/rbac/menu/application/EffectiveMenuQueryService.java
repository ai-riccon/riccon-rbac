package com.riccon.rbac.menu.application;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riccon.rbac.menu.api.MenuNodeDetails;
import com.riccon.rbac.menu.api.MenuPermissionNode;
import com.riccon.rbac.menu.api.MenuQueryApi;
import com.riccon.rbac.menu.domain.MenuEnableStatus;
import com.riccon.rbac.menu.domain.MenuNode;
import com.riccon.rbac.menu.domain.MenuNodeRepository;
import com.riccon.rbac.menu.domain.MenuType;

/**
 * IF-MENU-06 菜单节点自身及全部祖先启用状态最小实现，实时查询数据库不缓存授权结果。
 */
@Service
public class EffectiveMenuQueryService implements MenuQueryApi {

    private static final long ROOT_PARENT_ID = 0L;
    private static final int MAX_DEPTH = 128;
    private static final ZoneOffset BUSINESS_ZONE_OFFSET = ZoneOffset.ofHours(8);
    private static final DateTimeFormatter CREATE_TIME_FORMATTER = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

    private final MenuNodeRepository menuNodeRepository;

    public EffectiveMenuQueryService(MenuNodeRepository menuNodeRepository) {
        this.menuNodeRepository = menuNodeRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<MenuNodeDetails> findAllNodes() {
        List<MenuNode> rows = menuNodeRepository.findAllActive();
        if (rows == null || rows.isEmpty()) {
            return List.of();
        }
        Map<Long, NodeData> nodes = new HashMap<>();
        for (MenuNode node : rows) {
            nodes.put(
                    node.id(),
                    new NodeData(
                            node.id(),
                            node.parentId(),
                            node.permissionCode(),
                            node.enableStatus() == MenuEnableStatus.ENABLED));
        }
        List<MenuNodeDetails> result = new ArrayList<>(rows.size());
        for (MenuNode node : rows) {
            result.add(new MenuNodeDetails(
                    node.id(),
                    node.parentId(),
                    node.menuName(),
                    node.menuType().label(),
                    node.permissionCode(),
                    node.displayOrder(),
                    node.enableStatus().label(),
                    node.version(),
                    formatCreateTime(node.createTime()),
                    isEffective(node.id(), nodes)));
        }
        return result;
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

    @Override
    @Transactional(readOnly = true)
    public List<MenuPermissionNode> findPermissionNodesByIds(Collection<Long> menuIds) {
        if (menuIds == null || menuIds.isEmpty()) {
            return List.of();
        }
        List<MenuNode> rows = menuNodeRepository.findAllActive();
        Map<Long, MenuNode> nodesById = new HashMap<>();
        Map<Long, NodeData> nodes = new HashMap<>();
        if (rows != null) {
            for (MenuNode node : rows) {
                nodesById.put(node.id(), node);
                nodes.put(
                        node.id(),
                        new NodeData(
                                node.id(),
                                node.parentId(),
                                node.permissionCode(),
                                node.enableStatus() == MenuEnableStatus.ENABLED));
            }
        }
        List<MenuPermissionNode> result = new ArrayList<>();
        for (Long menuId : new LinkedHashSet<>(menuIds)) {
            if (menuId == null) {
                continue;
            }
            MenuNode node = nodesById.get(menuId);
            if (node == null || node.menuType() == MenuType.DIRECTORY) {
                continue;
            }
            result.add(new MenuPermissionNode(
                    node.id(),
                    node.parentId(),
                    node.menuName(),
                    node.menuType().label(),
                    node.permissionCode(),
                    isEffective(node.id(), nodes)));
        }
        return result;
    }

    private Map<Long, NodeData> loadNodes() {
        List<MenuNode> rows = menuNodeRepository.findAllActive();
        Map<Long, NodeData> nodes = new HashMap<>();
        if (rows == null) {
            return nodes;
        }
        for (MenuNode node : rows) {
            nodes.put(
                    node.id(),
                    new NodeData(
                            node.id(),
                            node.parentId(),
                            node.permissionCode(),
                            node.enableStatus() == MenuEnableStatus.ENABLED));
        }
        return nodes;
    }

    private String formatCreateTime(LocalDateTime createTime) {
        if (createTime == null) {
            return "";
        }
        return OffsetDateTime.of(createTime, BUSINESS_ZONE_OFFSET).format(CREATE_TIME_FORMATTER);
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

    private record NodeData(long id, long parentId, String permissionCode, boolean enabled) {
    }
}
