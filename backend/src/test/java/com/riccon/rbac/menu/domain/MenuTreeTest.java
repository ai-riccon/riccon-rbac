package com.riccon.rbac.menu.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * 菜单树聚合单元测试：同级排序、层级与唯一性校验顺序、不可变类型、循环保护、删除保护与生效状态计算。
 */
class MenuTreeTest {

    private static final LocalDateTime T0 = LocalDateTime.of(2027, 1, 1, 10, 0);

    @Test
    @Tag("AC-MENU-01-01")
    @Tag("AC-MENU-01-17")
    void buildTreeSortsSiblingsByDisplayOrderThenCreateTimeThenId() {
        MenuNode later = node(2, 1, "菜单晚", MenuType.MENU, "sys:m2", 1, MenuEnableStatus.ENABLED, T0.plusHours(1));
        MenuNode earlier = node(3, 1, "菜单早", MenuType.MENU, "sys:m1", 1, MenuEnableStatus.ENABLED, T0);
        MenuNode first = node(4, 1, "菜单先", MenuType.MENU, "sys:m0", 0 + 1, MenuEnableStatus.ENABLED, T0.plusHours(2));
        MenuNode root = node(1, 0, "系统管理", MenuType.DIRECTORY, null, 1, MenuEnableStatus.ENABLED, T0);
        MenuTree tree = new MenuTree(List.of(root, later, earlier, first));

        List<MenuTreeNode> roots = tree.buildTree();

        assertThat(roots).hasSize(1);
        assertThat(roots.get(0).node().id()).isEqualTo(1L);
        assertThat(roots.get(0).children()).extracting(child -> child.node().menuName())
                .containsExactly("菜单早", "菜单晚", "菜单先");
    }

    @Test
    @Tag("AC-MENU-01-02")
    void emptyNodesBuildEmptyTree() {
        MenuTree tree = new MenuTree(List.of());

        assertThat(tree.buildTree()).isEmpty();
        assertThat(tree.find(1L)).isEmpty();
        assertThat(tree.isEffective(1L)).isFalse();
    }

    @Test
    @Tag("AC-MENU-01-03")
    void validateCreateAcceptsDirectoryMenuButtonHierarchy() {
        MenuNode directory = node(1, 0, "系统管理", MenuType.DIRECTORY, null, 1, MenuEnableStatus.ENABLED, T0);
        MenuNode menu = node(2, 1, "菜单管理", MenuType.MENU, "sys:menu", 1, MenuEnableStatus.ENABLED, T0);
        MenuTree tree = new MenuTree(List.of(directory, menu));

        assertThatCode(() -> tree.validateCreate(0L, "新目录", MenuType.DIRECTORY, null, 1))
                .doesNotThrowAnyException();
        assertThatCode(() -> tree.validateCreate(1L, "新菜单", MenuType.MENU, "sys:new:menu", 1))
                .doesNotThrowAnyException();
        assertThatCode(() -> tree.validateCreate(2L, "新增按钮", MenuType.BUTTON, "sys:menu:create", 1))
                .doesNotThrowAnyException();
    }

    @Test
    @Tag("AC-MENU-01-04")
    @Tag("AC-MENU-01-12")
    void validateCreateEnforcesParentExistenceAndHierarchy() {
        MenuNode directory = node(1, 0, "目录", MenuType.DIRECTORY, null, 1, MenuEnableStatus.ENABLED, T0);
        MenuNode menu = node(2, 1, "菜单", MenuType.MENU, "sys:menu", 1, MenuEnableStatus.ENABLED, T0);
        MenuNode button = node(3, 2, "按钮", MenuType.BUTTON, "sys:button", 1, MenuEnableStatus.ENABLED, T0);
        MenuTree tree = new MenuTree(List.of(directory, menu, button));

        assertRule(() -> tree.validateCreate(999L, "孤儿", MenuType.MENU, "sys:orphan", 1), MenuError.PARENT_NOT_FOUND);
        assertRule(() -> tree.validateCreate(0L, "根按钮", MenuType.BUTTON, "sys:root:button", 1),
                MenuError.BUTTON_PARENT_MUST_BE_MENU);
        assertRule(() -> tree.validateCreate(1L, "目录下按钮", MenuType.BUTTON, "sys:dir:button", 1),
                MenuError.BUTTON_PARENT_MUST_BE_MENU);
        assertRule(() -> tree.validateCreate(3L, "按钮子节点", MenuType.BUTTON, "sys:btn:child", 1),
                MenuError.BUTTON_CANNOT_HAVE_CHILDREN);
        assertRule(() -> tree.validateCreate(2L, "菜单下菜单", MenuType.MENU, "sys:menu:child", 1),
                MenuError.HIERARCHY_MISMATCH);
        assertRule(() -> tree.validateCreate(2L, "菜单下目录", MenuType.DIRECTORY, null, 1),
                MenuError.HIERARCHY_MISMATCH);
    }

    @Test
    @Tag("AC-MENU-01-04")
    @Tag("AC-MENU-01-13")
    void validateCreateEnforcesPermissionCodeRulesIncludingDisabledNode() {
        MenuNode directory = node(1, 0, "目录", MenuType.DIRECTORY, null, 1, MenuEnableStatus.ENABLED, T0);
        MenuNode menu = node(2, 1, "菜单", MenuType.MENU, "sys:menu", 1, MenuEnableStatus.ENABLED, T0);
        MenuNode disabled = node(3, 1, "停用菜单", MenuType.MENU, "sys:disabled", 2, MenuEnableStatus.DISABLED, T0);
        MenuTree tree = new MenuTree(List.of(directory, menu, disabled));

        assertRule(() -> tree.validateCreate(1L, "缺标识", MenuType.MENU, null, 1), MenuError.PERMISSION_CODE_REQUIRED);
        assertRule(() -> tree.validateCreate(1L, "空白标识", MenuType.MENU, "  ", 1),
                MenuError.PERMISSION_CODE_REQUIRED);
        assertRule(() -> tree.validateCreate(0L, "带标识目录", MenuType.DIRECTORY, "sys:dir", 1),
                MenuError.DIRECTORY_PERMISSION_NOT_ALLOWED);
        assertRule(() -> tree.validateCreate(1L, "重复标识", MenuType.MENU, "sys:menu", 3),
                MenuError.PERMISSION_CODE_EXISTS);
        assertRule(() -> tree.validateCreate(1L, "重复停用标识", MenuType.MENU, "sys:disabled", 3),
                MenuError.PERMISSION_CODE_EXISTS);
    }

    @Test
    @Tag("AC-MENU-01-04")
    void validateCreateEnforcesSiblingNameAndPositiveDisplayOrder() {
        MenuNode directory = node(1, 0, "目录", MenuType.DIRECTORY, null, 1, MenuEnableStatus.ENABLED, T0);
        MenuNode menu = node(2, 1, "用户管理", MenuType.MENU, "sys:user:menu", 1, MenuEnableStatus.ENABLED, T0);
        MenuTree tree = new MenuTree(List.of(directory, menu));

        assertRule(() -> tree.validateCreate(1L, "用户管理", MenuType.MENU, "sys:user:menu2", 2),
                MenuError.SIBLING_NAME_EXISTS);
        assertThatCode(() -> tree.validateCreate(0L, "用户管理", MenuType.MENU, "sys:user:menu3", 2))
                .doesNotThrowAnyException();
        assertRule(() -> tree.validateCreate(1L, "零顺序", MenuType.MENU, "sys:zero", 0),
                MenuError.DISPLAY_ORDER_NOT_POSITIVE);
        assertRule(() -> tree.validateCreate(1L, "负顺序", MenuType.MENU, "sys:neg", -1),
                MenuError.DISPLAY_ORDER_NOT_POSITIVE);
    }

    @Test
    @Tag("AC-MENU-01-06")
    @Tag("AC-MENU-01-14")
    @Tag("AC-MENU-01-15")
    void validateUpdateEnforcesTypeCycleHierarchyNameAndOrder() {
        MenuNode directoryA = node(1, 0, "目录A", MenuType.DIRECTORY, null, 1, MenuEnableStatus.ENABLED, T0);
        MenuNode directoryB = node(2, 0, "目录B", MenuType.DIRECTORY, null, 2, MenuEnableStatus.ENABLED, T0);
        MenuNode menu = node(3, 1, "菜单M", MenuType.MENU, "sys:menu:m", 1, MenuEnableStatus.ENABLED, T0);
        MenuNode sibling = node(4, 1, "菜单N", MenuType.MENU, "sys:menu:n", 2, MenuEnableStatus.ENABLED, T0);
        MenuNode button = node(5, 3, "按钮B", MenuType.BUTTON, "sys:button:b", 1, MenuEnableStatus.ENABLED, T0);
        MenuTree tree = new MenuTree(List.of(directoryA, directoryB, menu, sibling, button));

        assertRule(() -> tree.validateUpdate(menu, 1L, "菜单M", MenuType.BUTTON, "sys:menu:m", 1),
                MenuError.MENU_TYPE_IMMUTABLE);
        assertRule(() -> tree.validateUpdate(directoryA, 1L, "目录A", MenuType.DIRECTORY, null, 1),
                MenuError.MOVE_TO_SELF_OR_DESCENDANT);
        assertRule(() -> tree.validateUpdate(directoryA, 3L, "目录A", MenuType.DIRECTORY, null, 1),
                MenuError.MOVE_TO_SELF_OR_DESCENDANT);
        assertRule(() -> tree.validateUpdate(button, 0L, "按钮B", MenuType.BUTTON, "sys:button:b", 1),
                MenuError.BUTTON_PARENT_MUST_BE_MENU);
        assertRule(() -> tree.validateUpdate(menu, 4L, "菜单M", MenuType.MENU, "sys:menu:m", 1),
                MenuError.HIERARCHY_MISMATCH);
        assertRule(() -> tree.validateUpdate(menu, 1L, "菜单N", MenuType.MENU, "sys:menu:m", 1),
                MenuError.SIBLING_NAME_EXISTS);
        assertRule(() -> tree.validateUpdate(menu, 1L, "菜单M", MenuType.MENU, "sys:menu:m", 0),
                MenuError.DISPLAY_ORDER_NOT_POSITIVE);
        assertThatCode(() -> tree.validateUpdate(menu, 2L, "菜单M", MenuType.MENU, "sys:menu:m", 2))
                .doesNotThrowAnyException();
        assertThatCode(() -> tree.validateUpdate(menu, 1L, "菜单M", MenuType.MENU, "sys:menu:m", 3))
                .doesNotThrowAnyException();
    }

    @Test
    @Tag("AC-MENU-01-09")
    void validateDeleteRejectsNodeWithChildrenAndAllowsLeaf() {
        MenuNode directory = node(1, 0, "目录", MenuType.DIRECTORY, null, 1, MenuEnableStatus.ENABLED, T0);
        MenuNode menu = node(2, 1, "菜单", MenuType.MENU, "sys:menu", 1, MenuEnableStatus.ENABLED, T0);
        MenuTree tree = new MenuTree(List.of(directory, menu));

        assertRule(() -> tree.validateDelete(directory), MenuError.CHILDREN_EXIST);
        assertThatCode(() -> tree.validateDelete(menu)).doesNotThrowAnyException();
    }

    @Test
    @Tag("AC-MENU-01-16")
    void isEffectiveRequiresSelfAndAllAncestorsEnabled() {
        MenuNode directory = node(1, 0, "目录", MenuType.DIRECTORY, null, 1, MenuEnableStatus.DISABLED, T0);
        MenuNode menu = node(2, 1, "菜单", MenuType.MENU, "sys:menu", 1, MenuEnableStatus.ENABLED, T0);
        MenuNode button = node(3, 2, "按钮", MenuType.BUTTON, "sys:button", 1, MenuEnableStatus.ENABLED, T0);
        MenuNode enabledRoot = node(4, 0, "启用目录", MenuType.DIRECTORY, null, 1, MenuEnableStatus.ENABLED, T0);
        MenuNode disabledSelf = node(5, 4, "停用菜单", MenuType.MENU, "sys:disabled", 1, MenuEnableStatus.DISABLED, T0);
        MenuTree tree = new MenuTree(List.of(directory, menu, button, enabledRoot, disabledSelf));

        assertThat(tree.isEffective(2L)).isFalse();
        assertThat(tree.isEffective(3L)).isFalse();
        assertThat(tree.isEffective(4L)).isTrue();
        assertThat(tree.isEffective(5L)).isFalse();
        assertThat(tree.isEffective(999L)).isFalse();
    }

    private void assertRule(Runnable action, MenuError expected) {
        assertThatThrownBy(action::run)
                .isInstanceOf(MenuRuleException.class)
                .satisfies(error -> {
                    MenuRuleException rule = (MenuRuleException) error;
                    assertThat(rule.getError()).isEqualTo(expected);
                    assertThat(rule.getCode()).isEqualTo(expected.getCode());
                });
    }

    private MenuNode node(
            long id,
            long parentId,
            String menuName,
            MenuType menuType,
            String permissionCode,
            int displayOrder,
            MenuEnableStatus status,
            LocalDateTime createTime) {
        return new MenuNode(id, parentId, menuName, menuType, permissionCode, displayOrder, status, 0, createTime);
    }
}
