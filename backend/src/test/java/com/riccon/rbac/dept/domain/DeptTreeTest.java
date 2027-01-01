package com.riccon.rbac.dept.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * 部门树领域规则单元测试：同级排序、层级防循环、根部门保护、同级名称唯一、正整数顺序与子树查询。
 */
class DeptTreeTest {

    private static final LocalDateTime BASE = LocalDateTime.of(2027, 1, 1, 10, 0);

    @Test
    void buildTreeSortsSiblingsByDisplayOrderThenCreateTimeThenId() {
        DeptNode root = node(1, 0, "根部门", 1, "", true, 0, BASE);
        DeptNode childA = node(2, 1, "部门A", 2, "", false, 0, BASE.plusMinutes(2));
        DeptNode childB = node(3, 1, "部门B", 1, "", false, 0, BASE.plusMinutes(3));
        DeptNode childC = node(4, 1, "部门C", 2, "", false, 0, BASE.plusMinutes(1));
        DeptNode grandChild = node(5, 2, "部门A1", 1, "", false, 0, BASE.plusMinutes(4));
        DeptTree tree = new DeptTree(List.of(root, childA, childB, childC, grandChild));

        List<DeptTreeNode> result = tree.buildTree();

        assertThat(result).hasSize(1);
        DeptTreeNode rootNode = result.get(0);
        assertThat(rootNode.node().id()).isEqualTo(1L);
        assertThat(rootNode.children()).extracting(item -> item.node().id()).containsExactly(3L, 4L, 2L);
        assertThat(rootNode.children().get(2).children()).extracting(item -> item.node().id()).containsExactly(5L);
    }

    @Test
    void validateCreateRejectsMissingParentBeforeSiblingNameAndDisplayOrder() {
        DeptTree tree = tree();

        assertThatThrownBy(() -> tree.validateCreate(999L, "部门A", 0))
                .isInstanceOf(DeptRuleException.class)
                .extracting(ex -> ((DeptRuleException) ex).getError())
                .isEqualTo(DeptError.PARENT_NOT_FOUND);
        assertThatThrownBy(() -> tree.validateCreate(0L, "新部门", 1))
                .isInstanceOf(DeptRuleException.class)
                .extracting(ex -> ((DeptRuleException) ex).getError())
                .isEqualTo(DeptError.PARENT_NOT_FOUND);
        assertThatThrownBy(() -> tree.validateCreate(1L, "部门A", 1))
                .isInstanceOf(DeptRuleException.class)
                .extracting(ex -> ((DeptRuleException) ex).getError())
                .isEqualTo(DeptError.DUPLICATE_SIBLING_NAME);
        assertThatThrownBy(() -> tree.validateCreate(1L, "新部门", 0))
                .isInstanceOf(DeptRuleException.class)
                .extracting(ex -> ((DeptRuleException) ex).getError())
                .isEqualTo(DeptError.DISPLAY_ORDER_NOT_POSITIVE);
        assertThatThrownBy(() -> tree.validateCreate(1L, "新部门", -2))
                .isInstanceOf(DeptRuleException.class)
                .extracting(ex -> ((DeptRuleException) ex).getError())
                .isEqualTo(DeptError.DISPLAY_ORDER_NOT_POSITIVE);
        assertThatCode(() -> tree.validateCreate(1L, "新部门", 1)).doesNotThrowAnyException();
    }

    @Test
    void validateUpdateEnforcesRootProtectionAndCycleRules() {
        DeptTree tree = tree();
        DeptNode root = tree.find(1L).orElseThrow();
        DeptNode deptA = tree.find(2L).orElseThrow();
        DeptNode deptB = tree.find(3L).orElseThrow();
        DeptNode deptC = tree.find(4L).orElseThrow();

        assertThatThrownBy(() -> tree.validateUpdate(root, 999L, "根部门", 1))
                .isInstanceOf(DeptRuleException.class)
                .extracting(ex -> ((DeptRuleException) ex).getError())
                .isEqualTo(DeptError.ROOT_PARENT_CHANGE_FORBIDDEN);
        assertThatThrownBy(() -> tree.validateUpdate(deptA, 0L, "部门A", 1))
                .isInstanceOf(DeptRuleException.class)
                .extracting(ex -> ((DeptRuleException) ex).getError())
                .isEqualTo(DeptError.PARENT_NOT_FOUND);
        assertThatThrownBy(() -> tree.validateUpdate(deptA, deptA.id(), "部门A", 1))
                .isInstanceOf(DeptRuleException.class)
                .extracting(ex -> ((DeptRuleException) ex).getError())
                .isEqualTo(DeptError.MOVE_TO_SELF_OR_DESCENDANT);
        assertThatThrownBy(() -> tree.validateUpdate(deptA, deptB.id(), "部门A", 1))
                .isInstanceOf(DeptRuleException.class)
                .extracting(ex -> ((DeptRuleException) ex).getError())
                .isEqualTo(DeptError.MOVE_TO_SELF_OR_DESCENDANT);
        assertThatThrownBy(() -> tree.validateUpdate(deptA, 999L, "部门A", 1))
                .isInstanceOf(DeptRuleException.class)
                .extracting(ex -> ((DeptRuleException) ex).getError())
                .isEqualTo(DeptError.PARENT_NOT_FOUND);
        assertThatThrownBy(() -> tree.validateUpdate(deptA, 1L, "部门C", 1))
                .isInstanceOf(DeptRuleException.class)
                .extracting(ex -> ((DeptRuleException) ex).getError())
                .isEqualTo(DeptError.DUPLICATE_SIBLING_NAME);
        assertThatThrownBy(() -> tree.validateUpdate(deptA, 1L, "部门A", 0))
                .isInstanceOf(DeptRuleException.class)
                .extracting(ex -> ((DeptRuleException) ex).getError())
                .isEqualTo(DeptError.DISPLAY_ORDER_NOT_POSITIVE);
        assertThatCode(() -> tree.validateUpdate(deptA, deptC.id(), "部门A", 1))
                .doesNotThrowAnyException();
        assertThatCode(() -> tree.validateUpdate(root, 0L, "集团总部", 1))
                .doesNotThrowAnyException();
    }

    @Test
    void validateDeleteProtectsRootAndNonLeaf() {
        DeptTree tree = tree();
        DeptNode root = tree.find(1L).orElseThrow();
        DeptNode deptA = tree.find(2L).orElseThrow();
        DeptNode deptB = tree.find(3L).orElseThrow();

        assertThatThrownBy(() -> tree.validateDelete(root))
                .isInstanceOf(DeptRuleException.class)
                .extracting(ex -> ((DeptRuleException) ex).getError())
                .isEqualTo(DeptError.ROOT_DELETE_FORBIDDEN);
        assertThatThrownBy(() -> tree.validateDelete(deptA))
                .isInstanceOf(DeptRuleException.class)
                .extracting(ex -> ((DeptRuleException) ex).getError())
                .isEqualTo(DeptError.CHILDREN_EXIST);
        assertThatCode(() -> tree.validateDelete(deptB)).doesNotThrowAnyException();
    }

    @Test
    void subtreeQueriesReturnSelfAndAllDescendants() {
        DeptTree tree = new DeptTree(List.of(
                node(1, 0, "根部门", 1, "", true, 0, BASE),
                node(2, 1, "部门A", 1, "", false, 0, BASE),
                node(3, 2, "部门A1", 1, "", false, 0, BASE),
                node(4, 1, "部门C", 2, "", false, 0, BASE)));

        assertThat(tree.isSelfOrDescendant(1L, 1L)).isTrue();
        assertThat(tree.isSelfOrDescendant(1L, 3L)).isTrue();
        assertThat(tree.isSelfOrDescendant(2L, 3L)).isTrue();
        assertThat(tree.isSelfOrDescendant(3L, 2L)).isFalse();
        assertThat(tree.isSelfOrDescendant(2L, 4L)).isFalse();
        assertThat(tree.isSelfOrDescendant(999L, 2L)).isFalse();
        assertThat(tree.selfAndDescendantIds(1L)).containsExactlyInAnyOrder(1L, 2L, 3L, 4L);
        assertThat(tree.selfAndDescendantIds(2L)).containsExactlyInAnyOrder(2L, 3L);
        assertThat(tree.selfAndDescendantIds(3L)).containsExactly(3L);
        assertThat(tree.selfAndDescendantIds(999L)).isEmpty();
    }

    private DeptTree tree() {
        return new DeptTree(List.of(
                node(1, 0, "根部门", 1, "", true, 0, BASE),
                node(2, 1, "部门A", 1, "", false, 0, BASE),
                node(3, 2, "部门B", 1, "", false, 0, BASE),
                node(4, 1, "部门C", 2, "", false, 0, BASE)));
    }

    private DeptNode node(
            long id,
            long parentId,
            String deptName,
            int displayOrder,
            String remark,
            boolean root,
            int version,
            LocalDateTime createTime) {
        return new DeptNode(id, parentId, deptName, displayOrder, remark, root, version, createTime);
    }
}
