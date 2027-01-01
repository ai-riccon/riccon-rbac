package com.riccon.rbac.menu.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.riccon.rbac.menu.api.MenuNodeDetails;
import com.riccon.rbac.menu.api.MenuPermissionNode;
import com.riccon.rbac.menu.domain.MenuEnableStatus;
import com.riccon.rbac.menu.domain.MenuNode;
import com.riccon.rbac.menu.domain.MenuNodeRepository;
import com.riccon.rbac.menu.domain.MenuType;

/**
 * IF-MENU-06 全量菜单节点查询单元测试，覆盖目录/菜单/按钮元数据、排序字段与祖先停用生效状态。
 */
class EffectiveMenuQueryServiceNodeCatalogTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2027, 1, 1, 10, 0);

    @Tag("AC-ROLE-02-08")
    @Test
    void findAllNodesReturnsAllTypesWithMetadataAndEffectiveFlags() {
        FakeMenuNodeRepository repository = new FakeMenuNodeRepository(List.of(
                node(1L, 0L, "系统管理", MenuType.DIRECTORY, null, 1, MenuEnableStatus.ENABLED, 2),
                node(2L, 1L, "用户管理", MenuType.MENU, "sys:user:list", 2, MenuEnableStatus.ENABLED, 3),
                node(3L, 2L, "新增用户", MenuType.BUTTON, "sys:user:create", 1, MenuEnableStatus.ENABLED, 4),
                node(4L, 0L, "停用菜单", MenuType.MENU, "sys:off", 1, MenuEnableStatus.DISABLED, 5),
                node(5L, 4L, "停用菜单下按钮", MenuType.BUTTON, "sys:off:btn", 1, MenuEnableStatus.ENABLED, 6),
                node(6L, 0L, "空目录", MenuType.DIRECTORY, null, 3, MenuEnableStatus.ENABLED, 0)));
        EffectiveMenuQueryService service = new EffectiveMenuQueryService(repository);

        List<MenuNodeDetails> nodes = service.findAllNodes();

        assertThat(nodes).hasSize(6);
        MenuNodeDetails menu = find(nodes, 2L);
        assertThat(menu.parentId()).isEqualTo(1L);
        assertThat(menu.menuName()).isEqualTo("用户管理");
        assertThat(menu.menuType()).isEqualTo("MENU");
        assertThat(menu.permissionCode()).isEqualTo("sys:user:list");
        assertThat(menu.displayOrder()).isEqualTo(2);
        assertThat(menu.enableStatus()).isEqualTo("ENABLED");
        assertThat(menu.version()).isEqualTo(3);
        assertThat(menu.createTime()).isEqualTo("2027-01-01T10:00:00+08:00");
        assertThat(menu.effective()).isTrue();
        MenuNodeDetails directory = find(nodes, 1L);
        assertThat(directory.menuType()).isEqualTo("DIRECTORY");
        assertThat(directory.permissionCode()).isNull();
        assertThat(directory.effective()).isTrue();
        assertThat(find(nodes, 4L).effective()).isFalse();
        assertThat(find(nodes, 5L).effective()).isFalse();
        assertThat(find(nodes, 6L).effective()).isTrue();
    }

    @Tag("AC-ROLE-02-08")
    @Test
    void findAllNodesReturnsEmptyListWhenNoActiveNodes() {
        EffectiveMenuQueryService service = new EffectiveMenuQueryService(new FakeMenuNodeRepository(List.of()));

        assertThat(service.findAllNodes()).isEmpty();
    }

    @Tag("AC-ROLE-02-07")
    @Test
    void existingPermissionNodeQueryStillExcludesDirectoriesAndKeepsEffectiveFlag() {
        FakeMenuNodeRepository repository = new FakeMenuNodeRepository(List.of(
                node(1L, 0L, "系统管理", MenuType.DIRECTORY, null, 1, MenuEnableStatus.ENABLED, 0),
                node(2L, 1L, "用户管理", MenuType.MENU, "sys:user:list", 1, MenuEnableStatus.ENABLED, 0),
                node(3L, 2L, "新增用户", MenuType.BUTTON, "sys:user:create", 1, MenuEnableStatus.ENABLED, 0),
                node(4L, 0L, "停用菜单", MenuType.MENU, "sys:off", 1, MenuEnableStatus.DISABLED, 0),
                node(5L, 4L, "停用菜单下按钮", MenuType.BUTTON, "sys:off:btn", 1, MenuEnableStatus.ENABLED, 0)));
        EffectiveMenuQueryService service = new EffectiveMenuQueryService(repository);

        List<MenuPermissionNode> nodes = service.findPermissionNodesByIds(List.of(1L, 2L, 3L, 4L, 5L, 999L));

        assertThat(nodes).extracting(MenuPermissionNode::menuId).containsExactly(2L, 3L, 4L, 5L);
        assertThat(nodes).extracting(MenuPermissionNode::effective).containsExactly(true, true, false, false);
        assertThat(service.isEffective(2L)).isTrue();
        assertThat(service.isEffective(5L)).isFalse();
        assertThat(service.findEffectiveMenuIdsByPermissionCodes(List.of("sys:user:create")))
                .containsExactly(3L);
    }

    private MenuNodeDetails find(List<MenuNodeDetails> nodes, long menuId) {
        return nodes.stream().filter(node -> node.menuId() == menuId).findFirst().orElseThrow();
    }

    private MenuNode node(
            long id, long parentId, String name, MenuType type, String code, int displayOrder,
            MenuEnableStatus status, int version) {
        return new MenuNode(id, parentId, name, type, code, displayOrder, status, version, NOW);
    }

    private static final class FakeMenuNodeRepository implements MenuNodeRepository {

        private final List<MenuNode> nodes;

        private FakeMenuNodeRepository(List<MenuNode> nodes) {
            this.nodes = nodes;
        }

        @Override
        public List<MenuNode> findAllActive() {
            return nodes;
        }

        @Override
        public List<MenuNode> findAllActiveForUpdate() {
            return nodes;
        }

        @Override
        public Optional<MenuNode> findById(long menuId) {
            return nodes.stream().filter(node -> node.id() == menuId).findFirst();
        }

        @Override
        public long insert(MenuNode node) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean updateInfo(
                long menuId, int expectedVersion, long parentId, String menuName, String permissionCode,
                int displayOrder, MenuEnableStatus enableStatus, LocalDateTime updateTime) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean updateStatus(
                long menuId, int expectedVersion, MenuEnableStatus enableStatus, LocalDateTime updateTime) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean logicalDelete(long menuId, int expectedVersion, LocalDateTime updateTime) {
            throw new UnsupportedOperationException();
        }
    }
}
