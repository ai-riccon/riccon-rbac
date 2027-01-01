<script setup lang="ts">
import type { MenuTreeNode } from '@/api/menu';
import { menuTypeLabel, type MenuTreeRow } from '@/views/menu/menuFormat';

defineOptions({ name: 'MenuTreeTable' });

const props = withDefaults(
  defineProps<{
    rows: MenuTreeRow[];
    readOnly?: boolean;
    loading?: boolean;
    submitting?: boolean;
  }>(),
  {
    readOnly: false,
    loading: false,
    submitting: false,
  },
);

const emit = defineEmits<{
  toggle: [menuId: string];
  addChild: [node: MenuTreeNode];
  edit: [node: MenuTreeNode];
  disable: [node: MenuTreeNode, event: MouseEvent];
  enable: [node: MenuTreeNode, event: MouseEvent];
  delete: [node: MenuTreeNode, event: MouseEvent];
}>();

function badgeClass(menuType: MenuTreeNode['menuType']): string {
  return `menu-type-badge menu-type-${menuType.toLowerCase()}`;
}

function statusClass(statusKind: MenuTreeRow['statusKind']): string {
  return `status-badge status-${statusKind}`;
}
</script>

<template>
  <div class="menu-tree-scroll">
    <table class="menu-table">
      <thead>
        <tr>
          <th scope="col">节点名称</th>
          <th scope="col">显示顺序</th>
          <th scope="col">状态</th>
          <th scope="col">操作</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="row in props.rows" :key="row.node.menuId">
          <td class="menu-node-cell">
            <div class="menu-name-line">
              <span
                v-for="level in row.depth"
                :key="`indent-${row.node.menuId}-${level}`"
                class="indent-unit"
                aria-hidden="true"
              ></span>
              <button
                v-if="row.hasChildren"
                type="button"
                class="expand-button"
                :aria-label="`${row.expanded ? '收起' : '展开'}${row.node.menuName}`"
                :aria-expanded="row.expanded"
                :disabled="props.loading"
                @click="emit('toggle', row.node.menuId)"
              >
                {{ row.expanded ? '▾' : '▸' }}
              </button>
              <span v-else class="expand-placeholder" aria-hidden="true"></span>
              <span class="menu-name">{{ row.node.menuName }}</span>
              <span :class="badgeClass(row.node.menuType)">{{ menuTypeLabel(row.node.menuType) }}</span>
            </div>
            <div class="menu-meta-line">
              <span v-if="row.node.permissionCode" class="permission-code">{{ row.node.permissionCode }}</span>
              <span v-if="!row.effective" class="inactive-note">{{ row.statusLabel }}</span>
            </div>
          </td>
          <td class="order-cell">{{ row.node.displayOrder }}</td>
          <td class="status-cell">
            <span :class="statusClass(row.statusKind)">{{ row.statusLabel }}</span>
          </td>
          <td class="actions-cell">
            <template v-if="props.readOnly">
              <span class="action-placeholder">—</span>
            </template>
            <template v-else>
              <button
                v-if="row.node.menuType !== 'BUTTON'"
                type="button"
                class="text-button"
                :disabled="props.loading || props.submitting"
                @click="emit('addChild', row.node)"
              >
                新增下级
              </button>
              <span v-if="row.node.menuType === 'BUTTON'" class="action-reason">按钮不可包含子节点</span>
              <button
                type="button"
                class="text-button"
                :disabled="props.loading || props.submitting"
                @click="emit('edit', row.node)"
              >
                编辑
              </button>
              <button
                v-if="row.node.enableStatus === 'ENABLED'"
                type="button"
                class="text-button"
                :disabled="props.loading || props.submitting"
                @click="emit('disable', row.node, $event)"
              >
                停用
              </button>
              <button
                v-else
                type="button"
                class="text-button"
                :disabled="props.loading || props.submitting"
                @click="emit('enable', row.node, $event)"
              >
                启用
              </button>
              <template v-if="row.hasOriginalChildren">
                <button
                  type="button"
                  class="text-button danger-text-button"
                  disabled
                  title="存在子节点，不可删除"
                >
                  删除
                </button>
                <span class="action-reason">存在子节点，不可删除</span>
              </template>
              <button
                v-else
                type="button"
                class="text-button danger-text-button"
                :disabled="props.loading || props.submitting"
                @click="emit('delete', row.node, $event)"
              >
                删除
              </button>
            </template>
          </td>
        </tr>
      </tbody>
    </table>
  </div>
</template>

<style scoped lang="scss" src="./MenuTreeTable.scss"></style>
