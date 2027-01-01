<script setup lang="ts">
import type { DeptTreeNode } from '@/api/dept';
import type { DeptTreeRow } from '@/views/dept/deptFormat';

defineOptions({ name: 'DeptTreeTable' });

const props = withDefaults(
  defineProps<{
    rows: DeptTreeRow[];
    readOnly?: boolean;
    loading?: boolean;
  }>(),
  {
    readOnly: false,
    loading: false,
  },
);

const emit = defineEmits<{
  toggle: [deptId: string];
  addChild: [node: DeptTreeNode];
  edit: [node: DeptTreeNode];
  delete: [node: DeptTreeNode, event: MouseEvent];
}>();

function deleteDisabledReason(node: DeptTreeNode): string {
  if (node.isRoot) {
    return '根部门不可删除';
  }
  if (node.children.length > 0) {
    return '存在下级部门，不可删除';
  }
  return '';
}
</script>

<template>
  <div class="dept-tree-scroll">
    <table class="dept-table">
      <thead>
        <tr>
          <th scope="col">部门</th>
          <th scope="col">显示顺序</th>
          <th scope="col">备注</th>
          <th scope="col">操作</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="row in props.rows" :key="row.node.deptId">
          <td class="dept-cell">
            <div class="dept-name-line">
              <span
                v-for="level in row.depth"
                :key="`indent-${row.node.deptId}-${level}`"
                class="indent-unit"
                aria-hidden="true"
              ></span>
              <button
                v-if="row.hasChildren"
                type="button"
                class="expand-button"
                :aria-label="`${row.expanded ? '收起' : '展开'}${row.node.deptName}`"
                :aria-expanded="row.expanded"
                :disabled="props.loading"
                @click="emit('toggle', row.node.deptId)"
              >
                {{ row.expanded ? '▾' : '▸' }}
              </button>
              <span v-else class="expand-placeholder" aria-hidden="true"></span>
              <span class="dept-name">{{ row.node.deptName }}</span>
              <span v-if="row.node.isRoot" class="root-badge">根部门</span>
              <span v-if="row.hasChildren" class="child-count">
                下级 {{ row.node.children.length }} 个
              </span>
            </div>
          </td>
          <td class="order-cell">{{ row.node.displayOrder }}</td>
          <td class="remark-cell">{{ row.node.remark || '—' }}</td>
          <td class="actions-cell">
            <template v-if="props.readOnly">
              <span class="action-placeholder">—</span>
            </template>
            <template v-else>
              <button
                type="button"
                class="text-button"
                :disabled="props.loading"
                @click="emit('addChild', row.node)"
              >
                新增下级
              </button>
              <button
                type="button"
                class="text-button"
                :disabled="props.loading"
                @click="emit('edit', row.node)"
              >
                编辑
              </button>
              <template v-if="deleteDisabledReason(row.node)">
                <button
                  type="button"
                  class="text-button danger-button"
                  disabled
                  :title="deleteDisabledReason(row.node)"
                >
                  删除
                </button>
                <span class="action-reason">{{ deleteDisabledReason(row.node) }}</span>
              </template>
              <button
                v-else
                type="button"
                class="text-button danger-button"
                :disabled="props.loading"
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

<style scoped lang="scss">
.dept-tree-scroll {
  max-height: var(--ric-layout-tree-scroll-max);
  overflow: auto;
  border: var(--ric-border-width) solid var(--ric-color-border-subtle);
  border-radius: var(--ric-radius-md);
  background: var(--ric-color-bg-surface);
}

.dept-table {
  width: 100%;
  border-collapse: collapse;
  font-size: var(--ric-font-size-14);
}

.dept-table th,
.dept-table td {
  padding: var(--ric-space-12);
  border-bottom: var(--ric-border-width) solid var(--ric-color-border-subtle);
  text-align: left;
  vertical-align: top;
}

.dept-table th {
  position: sticky;
  top: 0;
  background: var(--ric-color-bg-subtle);
  color: var(--ric-color-text-secondary);
  font-size: var(--ric-font-size-12);
  font-weight: var(--ric-font-weight-medium);
  white-space: nowrap;
}

.dept-table tbody tr:last-child td {
  border-bottom: 0;
}

.dept-name-line {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--ric-space-4);
  overflow-wrap: anywhere;
}

.indent-unit {
  display: inline-block;
  width: var(--ric-space-16);
  flex: 0 0 auto;
}

.expand-button,
.expand-placeholder {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: var(--ric-hit-target-min);
  height: var(--ric-hit-target-min);
  flex: 0 0 auto;
}

.expand-button {
  padding: 0;
  border: 0;
  border-radius: var(--ric-radius-sm);
  background: transparent;
  color: var(--ric-color-text-secondary);
  font-size: var(--ric-font-size-14);
  cursor: pointer;
}

.expand-button:hover:not(:disabled) {
  background: var(--ric-color-bg-hover);
  color: var(--ric-color-primary-default);
}

.dept-name {
  font-weight: var(--ric-font-weight-medium);
  overflow-wrap: anywhere;
}

.root-badge {
  padding: var(--ric-badge-padding-y) var(--ric-space-8);
  border-radius: var(--ric-radius-pill);
  background: var(--ric-color-primary-subtle);
  color: var(--ric-color-info-text);
  font-size: var(--ric-font-size-12);
  font-weight: var(--ric-font-weight-medium);
}

.child-count {
  color: var(--ric-color-text-muted);
  font-size: var(--ric-font-size-12);
}

.order-cell {
  white-space: nowrap;
  font-variant-numeric: tabular-nums;
}

.remark-cell {
  overflow-wrap: anywhere;
  white-space: pre-wrap;
  color: var(--ric-color-text-secondary);
}

.actions-cell {
  min-width: 220px;
}

.action-placeholder {
  color: var(--ric-color-text-muted);
}

.text-button {
  min-height: var(--ric-control-height-sm);
  padding: 0 var(--ric-space-8);
  border: 0;
  border-radius: var(--ric-radius-sm);
  background: transparent;
  color: var(--ric-color-primary-default);
  font-size: var(--ric-font-size-14);
  cursor: pointer;
}

.text-button:hover:not(:disabled) {
  color: var(--ric-color-primary-hover);
  text-decoration: underline;
}

.text-button.danger-button {
  color: var(--ric-color-danger-default);
}

.text-button.danger-button:hover:not(:disabled) {
  color: var(--ric-color-danger-hover);
}

.action-reason {
  color: var(--ric-color-text-muted);
  font-size: var(--ric-font-size-12);
  margin-left: var(--ric-space-4);
}

button:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
</style>
