package com.riccon.rbac.menu.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.riccon.rbac.menu.api.MenuPermissionNode;
import com.riccon.rbac.menu.domain.MenuEnableStatus;
import com.riccon.rbac.menu.domain.MenuNode;
import com.riccon.rbac.menu.domain.MenuNodeRepository;
import com.riccon.rbac.menu.domain.MenuType;

/**
 * IF-MENU-06 新增元数据/类型/生效性批量查询单元测试，覆盖目录排除、停用节点与祖先链影响。
 */
class EffectiveMenuQueryServicePermissionNodeTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2027, 1, 1, 10, 0);

    @Test
    @Tag("AC-ROLE-01-02")
    void returnsMetadataAndEffectiveFlagForMenuAndButtonOnly() {
        FakeMenuNodeRepository repository = new FakeMenuNodeRepository(List.of(
                node(1L, 0L, "系统管理", MenuType.DIRECTORY, null, MenuEnableStatus.ENABLED),
                node(2L, 1L, "用户管理", MenuType.MENU, "sys:user", MenuEnableStatus.ENABLED),
                node(3L, 2L, "新增用户", MenuType.BUTTON, "sys:user:create", MenuEnableStatus.ENABLED),
                node(4L, 0L, "停用菜单", MenuType.MENU, "sys:off", MenuEnableStatus.DISABLED),
                node(5L, 4L, "停用菜单下按钮", MenuType.BUTTON, "sys:off:btn", MenuEnableStatus.ENABLED)));
        EffectiveMenuQueryService service = new EffectiveMenuQueryService(repository);

        List<MenuPermissionNode> nodes = service.findPermissionNodesByIds(
                List.of(1L, 2L, 3L, 4L, 5L, 999L));

        assertThat(nodes).extracting(MenuPermissionNode::menuId).containsExactly(2L, 3L, 4L, 5L);
        MenuPermissionNode menu = nodes.get(0);
        assertThat(menu.parentId()).isEqualTo(1L);
        assertThat(menu.menuName()).isEqualTo("用户管理");
        assertThat(menu.menuType()).isEqualTo("MENU");
        assertThat(menu.permissionCode()).isEqualTo("sys:user");
        assertThat(menu.effective()).isTrue();
        assertThat(nodes.get(1).menuType()).isEqualTo("BUTTON");
        assertThat(nodes.get(1).effective()).isTrue();
        assertThat(nodes.get(2).effective()).isFalse();
        assertThat(nodes.get(3).effective()).isFalse();
    }

    @Test
    @Tag("AC-ROLE-01-08")
    void existingEffectiveQueriesRemainCompatible() {
        FakeMenuNodeRepository repository = new FakeMenuNodeRepository(List.of(
                node(2L, 0L, "用户管理", MenuType.MENU, "sys:user", MenuEnableStatus.ENABLED),
                node(3L, 2L, "新增用户", MenuType.BUTTON, "sys:user:create", MenuEnableStatus.ENABLED)));
        EffectiveMenuQueryService service = new EffectiveMenuQueryService(repository);

        assertThat(service.isEffective(2L)).isTrue();
        assertThat(service.isEffective(3L)).isTrue();
        assertThat(service.isEffective(999L)).isFalse();
        assertThat(service.findEffectiveMenuIdsByPermissionCodes(List.of("sys:user:create")))
                .containsExactly(3L);
    }

    @Test
    @Tag("AC-ROLE-01-02")
    void emptyAndNullRequestedIdsReturnEmptyListWithoutQueryingRepository() {
        FakeMenuNodeRepository repository = new FakeMenuNodeRepository(List.of());
        EffectiveMenuQueryService service = new EffectiveMenuQueryService(repository);

        assertThat(service.findPermissionNodesByIds(List.of())).isEmpty();
        assertThat(service.findPermissionNodesByIds(null)).isEmpty();
        assertThat(repository.findAllActiveCalls).isZero();
    }

    private MenuNode node(
            long id, long parentId, String name, MenuType type, String code, MenuEnableStatus status) {
        return new MenuNode(id, parentId, name, type, code, 1, status, 0, NOW);
    }

    private static final class FakeMenuNodeRepository implements MenuNodeRepository {

        private final List<MenuNode> nodes;
        private int findAllActiveCalls;

        private FakeMenuNodeRepository(List<MenuNode> nodes) {
            this.nodes = nodes;
        }

        @Override
        public List<MenuNode> findAllActive() {
            findAllActiveCalls++;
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
