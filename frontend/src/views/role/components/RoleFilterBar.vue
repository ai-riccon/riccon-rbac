<script setup lang="ts">
import { computed } from 'vue';

import type { RoleEnableStatus } from '@/api/role';
import { useRoleStore } from '@/stores/role';
import { ROLE_SORT_DESCRIPTION } from '@/views/role/roleFormat';

defineOptions({ name: 'RoleFilterBar' });

const emit = defineEmits<{
  query: [];
  clear: [];
  removeFilter: [field: 'roleName' | 'roleCode' | 'enableStatus'];
}>();

const store = useRoleStore();
const hasFilters = computed(
  () =>
    store.filters.roleName.trim().length > 0
    || store.filters.roleCode.trim().length > 0
    || store.filters.enableStatus !== 'ALL',
);
const chips = computed(() => {
  const items: Array<{ field: 'roleName' | 'roleCode' | 'enableStatus'; label: string }> = [];
  if (store.filters.roleName.trim()) {
    items.push({ field: 'roleName', label: `角色名称：${store.filters.roleName.trim()}` });
  }
  if (store.filters.roleCode.trim()) {
    items.push({ field: 'roleCode', label: `角色编码：${store.filters.roleCode.trim()}` });
  }
  if (store.filters.enableStatus !== 'ALL') {
    items.push({
      field: 'enableStatus',
      label: `状态：${store.filters.enableStatus === 'ENABLED' ? '启用' : '停用'}`,
    });
  }
  return items;
});

function setField(field: 'roleName' | 'roleCode' | 'enableStatus', value: string): void {
  if (field === 'enableStatus') {
    store.setFilters({ enableStatus: value as RoleEnableStatus | 'ALL' });
    return;
  }
  store.setFilters({ [field]: value });
}

function onRoleNameInput(event: Event): void {
  setField('roleName', (event.target as HTMLInputElement | null)?.value ?? '');
}

function onRoleCodeInput(event: Event): void {
  setField('roleCode', (event.target as HTMLInputElement | null)?.value ?? '');
}

function onStatusChange(event: Event): void {
  setField('enableStatus', (event.target as HTMLSelectElement | null)?.value ?? 'ALL');
}
</script>

<template>
  <section class="filter-bar" aria-label="角色筛选与排序说明">
    <label for="roleNameFilter" class="filter-label">角色名称（精确匹配）</label>
    <input
      id="roleNameFilter"
      type="search"
      class="filter-input"
      placeholder="输入角色名称（精确匹配）"
      :value="store.filters.roleName"
      :disabled="store.loading"
      @input="onRoleNameInput"
      @keydown.enter.prevent="emit('query')"
    />
    <label for="roleCodeFilter" class="filter-label">角色编码（精确匹配）</label>
    <input
      id="roleCodeFilter"
      type="search"
      class="filter-input"
      placeholder="输入角色编码（精确匹配）"
      :value="store.filters.roleCode"
      :disabled="store.loading"
      @input="onRoleCodeInput"
      @keydown.enter.prevent="emit('query')"
    />
    <label for="enableStatusFilter" class="filter-label">状态</label>
    <select
      id="enableStatusFilter"
      class="filter-select"
      :value="store.filters.enableStatus"
      :disabled="store.loading"
      @change="onStatusChange"
    >
      <option value="ALL">全部</option>
      <option value="ENABLED">启用</option>
      <option value="DISABLED">停用</option>
    </select>
    <button type="button" class="primary-button" :disabled="store.loading" @click="emit('query')">
      查询
    </button>
    <button
      v-if="hasFilters"
      type="button"
      class="secondary-button"
      :disabled="store.loading"
      @click="emit('clear')"
    >
      清除全部筛选
    </button>
    <div v-if="chips.length > 0" class="selected-conditions">
      <span>已选条件：</span>
      <span v-for="chip in chips" :key="chip.field" class="filter-chip">
        {{ chip.label }}
        <button
          type="button"
          class="chip-remove"
          :aria-label="`移除筛选 ${chip.label}`"
          @click="emit('removeFilter', chip.field)"
        >
          ×
        </button>
      </span>
    </div>
    <span class="sort-description">{{ ROLE_SORT_DESCRIPTION }}</span>
    <span class="role-count">共 {{ store.total }} 条</span>
  </section>
</template>
