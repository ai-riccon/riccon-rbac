<script setup lang="ts">
import { computed, ref } from 'vue';

import type { MenuTreeNode } from '@/api/menu';
import { ROLE_SEARCH_PLACEHOLDER } from '@/views/role/roleFormat';
import { countAssignableMenus, flattenPermissionTree, toggleSelectedMenuId } from '@/views/role/roleTree';

defineOptions({ name: 'RolePermissionTree' });

const props = withDefaults(
  defineProps<{
    modelValue: string[];
    tree: MenuTreeNode[];
    disabled?: boolean;
  }>(),
  { disabled: false },
);

const emit = defineEmits<{
  'update:modelValue': [value: string[]];
}>();

const searchKeyword = ref('');
const collapsedIds = ref<Set<string>>(new Set());
const searchActive = computed(() => searchKeyword.value.trim().length > 0);
const rows = computed(() =>
  flattenPermissionTree(
    props.tree,
    props.modelValue,
    searchKeyword.value,
    (node) => !searchActive.value && collapsedIds.value.has(node.menuId),
  ),
);
const assignableCount = computed(() => countAssignableMenus(props.tree));

function toggleCollapse(menuId: string): void {
  const next = new Set(collapsedIds.value);
  if (next.has(menuId)) {
    next.delete(menuId);
  } else {
    next.add(menuId);
  }
  collapsedIds.value = next;
}

function expandAll(): void {
  collapsedIds.value = new Set();
}

function collapseAll(): void {
  const ids = new Set<string>();
  const visit = (nodes: MenuTreeNode[]): void => {
    for (const node of nodes) {
      if (node.children.length > 0) {
        ids.add(node.menuId);
        visit(node.children);
      }
    }
  };
  visit(props.tree);
  collapsedIds.value = ids;
}

function handleToggle(menuId: string, event: Event): void {
  const target = event.target as HTMLInputElement | null;
  emit(
    'update:modelValue',
    toggleSelectedMenuId(props.tree, props.modelValue, menuId, Boolean(target?.checked)),
  );
}
</script>

<template>
  <div class="permission-tree">
    <div class="permission-toolbar">
      <input
        v-model="searchKeyword"
        data-testid="permission-search"
        type="search"
        class="permission-search"
        :placeholder="ROLE_SEARCH_PLACEHOLDER"
        :disabled="props.disabled"
      />
      <button type="button" class="tree-action" :disabled="props.disabled || searchActive" @click="expandAll">
        展开全部
      </button>
      <button type="button" class="tree-action" :disabled="props.disabled || searchActive" @click="collapseAll">
        收起全部
      </button>
      <span class="permission-count">
        已选 {{ props.modelValue.length }} 项（可分配 {{ assignableCount }} 项）
      </span>
    </div>
    <div class="permission-tree-scroll" role="group" aria-label="权限项">
      <div
        v-for="row in rows"
        :key="row.node.menuId"
        class="permission-row"
        :style="{ paddingLeft: `calc(var(--ric-space-8) * ${row.depth})` }"
      >
        <button
          v-if="row.node.children.length > 0 && !searchActive"
          type="button"
          class="tree-toggle"
          :aria-expanded="!collapsedIds.has(row.node.menuId)"
          :aria-label="`${collapsedIds.has(row.node.menuId) ? '展开' : '收起'} ${row.node.menuName}`"
          @click="toggleCollapse(row.node.menuId)"
        >
          {{ collapsedIds.has(row.node.menuId) ? '▸' : '▾' }}
        </button>
        <span v-else class="tree-toggle-placeholder" aria-hidden="true"></span>
        <label class="permission-label">
          <input
            type="checkbox"
            :data-menu-id="row.node.menuId"
            :checked="row.checked"
            :disabled="props.disabled || (!row.assignable && !row.checked)"
            :aria-describedby="!row.assignable ? `perm-reason-${row.node.menuId}` : undefined"
            @change="handleToggle(row.node.menuId, $event)"
          />
          <span class="permission-name">{{ row.node.menuName }}</span>
          <span class="permission-code">{{ row.node.permissionCode ?? '' }}</span>
        </label>
        <span
          v-if="!row.assignable"
          :id="`perm-reason-${row.node.menuId}`"
          class="permission-reason"
        >
          {{ row.checked ? row.reason + '；已分配但当前不可用，取消勾选可移除' : row.reason }}
        </span>
      </div>
      <p v-if="rows.length === 0" class="permission-empty">暂未分配权限项</p>
    </div>
  </div>
</template>

<style scoped lang="scss" src="./styles/RolePermissionTree.scss"></style>
