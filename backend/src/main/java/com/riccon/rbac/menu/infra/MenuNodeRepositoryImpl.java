package com.riccon.rbac.menu.infra;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.riccon.rbac.menu.domain.MenuEnableStatus;
import com.riccon.rbac.menu.domain.MenuNode;
import com.riccon.rbac.menu.domain.MenuNodeRepository;
import com.riccon.rbac.menu.domain.MenuType;

/**
 * 基于 MyBatis 的菜单节点仓储实现：负责持久化记录与领域对象转换及逻辑删除 SQL 执行。
 */
@Repository
public class MenuNodeRepositoryImpl implements MenuNodeRepository {

    private final MenuNodeMapper menuNodeMapper;

    public MenuNodeRepositoryImpl(MenuNodeMapper menuNodeMapper) {
        this.menuNodeMapper = menuNodeMapper;
    }

    @Override
    public List<MenuNode> findAllActive() {
        return toDomainList(menuNodeMapper.selectAllActive());
    }

    @Override
    public List<MenuNode> findAllActiveForUpdate() {
        return toDomainList(menuNodeMapper.selectAllActiveForUpdate());
    }

    @Override
    public Optional<MenuNode> findById(long menuId) {
        MenuNodeRecord record = menuNodeMapper.selectActiveById(menuId);
        return record == null ? Optional.empty() : Optional.of(toDomain(record));
    }

    @Override
    public long insert(MenuNode node) {
        MenuNodeRecord record = new MenuNodeRecord();
        record.setParentId(node.parentId());
        record.setMenuName(node.menuName());
        record.setMenuType(node.menuType().code());
        record.setPermissionCode(node.permissionCode());
        record.setDisplayOrder(node.displayOrder());
        record.setEnableStatus(node.enableStatus().code());
        record.setCreateTime(node.createTime());
        record.setUpdateTime(node.createTime());
        menuNodeMapper.insert(record);
        return record.getId() == null ? 0L : record.getId();
    }

    @Override
    public boolean updateInfo(
            long menuId,
            int expectedVersion,
            long parentId,
            String menuName,
            String permissionCode,
            int displayOrder,
            MenuEnableStatus enableStatus,
            LocalDateTime updateTime) {
        return menuNodeMapper.updateInfo(
                menuId,
                expectedVersion,
                parentId,
                menuName,
                permissionCode,
                displayOrder,
                enableStatus.code(),
                updateTime) == 1;
    }

    @Override
    public boolean updateStatus(
            long menuId, int expectedVersion, MenuEnableStatus enableStatus, LocalDateTime updateTime) {
        return menuNodeMapper.updateStatus(menuId, expectedVersion, enableStatus.code(), updateTime) == 1;
    }

    @Override
    public boolean logicalDelete(long menuId, int expectedVersion, LocalDateTime updateTime) {
        return menuNodeMapper.logicalDelete(menuId, expectedVersion, updateTime) == 1;
    }

    private List<MenuNode> toDomainList(List<MenuNodeRecord> records) {
        List<MenuNode> nodes = new ArrayList<>();
        if (records == null) {
            return nodes;
        }
        for (MenuNodeRecord record : records) {
            nodes.add(toDomain(record));
        }
        return nodes;
    }

    private MenuNode toDomain(MenuNodeRecord record) {
        return new MenuNode(
                record.getId() == null ? 0L : record.getId(),
                record.getParentId() == null ? 0L : record.getParentId(),
                record.getMenuName() == null ? "" : record.getMenuName(),
                MenuType.fromCode(record.getMenuType() == null ? 1 : record.getMenuType()),
                record.getPermissionCode(),
                record.getDisplayOrder() == null ? 0 : record.getDisplayOrder(),
                MenuEnableStatus.fromCode(record.getEnableStatus() == null ? 1 : record.getEnableStatus()),
                record.getVersion() == null ? 0 : record.getVersion(),
                record.getCreateTime());
    }
}
