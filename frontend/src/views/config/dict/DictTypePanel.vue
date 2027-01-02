<script setup lang="ts">
import { computed, reactive, watch } from 'vue';

import type { DictTypeItem } from '@/api/config-dict';
import type { DictTypeFilters } from '@/stores/config-dict';
import {
  DICT_TYPE_SORT_DESCRIPTION,
  enableStatusLabel,
} from '@/views/config/dict/configDictFormat';

defineOptions({ name: 'DictTypePanel' });

const props = defineProps<{
  types: DictTypeItem[];
  total: number;
  pageNum: number;
  pageSize: number;
  loading: boolean;
  filters: DictTypeFilters;
  selectedTypeId: string | null;
  canCreate: boolean;
  submitting: boolean;
}>();

const emit = defineEmits<{
  query: [filters: DictTypeFilters];
  clear: [];
  'remove-filter': [field: 'dictName' | 'dictCode' | 'enableStatus'];
  select: [type: DictTypeItem];
  'page-change': [pageNum: number];
  'page-size-change': [pageSize: number];
  create: [];
}>();

const draft = reactive<DictTypeFilters>({ ...props.filters });
watch(
  () => props.filters,
  (next) => {
    draft.dictName = next.dictName;
    draft.dictCode = next.dictCode;
    draft.enableStatus = next.enableStatus;
  },
  { deep: true },
);

const hasActiveFilters = computed(() => (
  props.filters.dictName.length > 0
  || props.filters.dictCode.length > 0
  || props.filters.enableStatus !== 'ALL'
));
const pageCount = computed(() => Math.max(1, Math.ceil(props.total / props.pageSize)));

function submitQuery(): void {
  if (props.loading) {
    return;
  }
  emit('query', {
    dictName: draft.dictName,
    dictCode: draft.dictCode,
    enableStatus: draft.enableStatus,
  });
}

function onPageSizeChange(event: Event): void {
  const value = Number((event.target as HTMLSelectElement | null)?.value ?? '20');
  emit('page-size-change', value);
}
</script>

<template>
  <section class="dict-type-panel" aria-label="字典类型列表区">
    <form class="type-filter-form" aria-label="字典类型筛选条件" @submit.prevent="submitQuery">
      <div class="filter-field">
        <label for="dictTypeNameFilter">字典类型名称</label>
        <input
          id="dictTypeNameFilter"
          v-model="draft.dictName"
          type="text"
          maxlength="128"
          placeholder="精确匹配，如 用户状态"
          :disabled="loading"
        />
      </div>
      <div class="filter-field">
        <label for="dictTypeCodeFilter">字典类型编码</label>
        <input
          id="dictTypeCodeFilter"
          v-model="draft.dictCode"
          type="text"
          maxlength="64"
          placeholder="精确匹配，如 user_status"
          :disabled="loading"
        />
      </div>
      <div class="filter-field">
        <label for="dictTypeStatusFilter">状态</label>
        <select id="dictTypeStatusFilter" v-model="draft.enableStatus" :disabled="loading">
          <option value="ALL">全部</option>
          <option value="ENABLED">启用</option>
          <option value="DISABLED">停用</option>
        </select>
      </div>
      <div class="filter-actions">
        <button type="button" class="primary-button" :disabled="loading" @click="submitQuery">查询</button>
        <button type="button" class="secondary-button" :disabled="loading" @click="emit('clear')">
          清除全部筛选
        </button>
      </div>
    </form>

    <h2 class="panel-title">字典类型</h2>
    <div class="type-toolbar">
      <span class="sort-description">{{ DICT_TYPE_SORT_DESCRIPTION }}</span>
      <span class="type-total">共 {{ total }} 条</span>
    </div>

    <div v-if="hasActiveFilters" class="filter-chips" aria-label="已选筛选条件">
      <span v-if="filters.dictName" class="filter-chip">
        字典类型名称：{{ filters.dictName }}
        <button
          type="button"
          :aria-label="`移除字典类型名称筛选 ${filters.dictName}`"
          @click="emit('remove-filter', 'dictName')"
        >
          ×
        </button>
      </span>
      <span v-if="filters.dictCode" class="filter-chip">
        字典类型编码：{{ filters.dictCode }}
        <button
          type="button"
          :aria-label="`移除字典类型编码筛选 ${filters.dictCode}`"
          @click="emit('remove-filter', 'dictCode')"
        >
          ×
        </button>
      </span>
      <span v-if="filters.enableStatus !== 'ALL'" class="filter-chip">
        状态：{{ enableStatusLabel(filters.enableStatus) }}
        <button
          type="button"
          :aria-label="`移除状态筛选 ${enableStatusLabel(filters.enableStatus)}`"
          @click="emit('remove-filter', 'enableStatus')"
        >
          ×
        </button>
      </span>
    </div>

    <div
      v-if="loading && types.length === 0"
      class="state-card skeleton-card"
      role="status"
      aria-busy="true"
      aria-label="正在加载字典类型…"
    >
      <p class="sr-only">正在加载字典类型…</p>
      <div v-for="row in 5" :key="row" class="skeleton-row" aria-hidden="true"></div>
    </div>

    <div v-else-if="types.length === 0" class="state-card">
      <template v-if="hasActiveFilters">
        <p class="state-title">没有符合筛选条件的字典类型</p>
        <button type="button" class="secondary-button" @click="emit('clear')">清除全部筛选</button>
      </template>
      <template v-else>
        <p class="state-title">暂无字典类型</p>
        <button
          v-if="canCreate"
          type="button"
          class="primary-button"
          :disabled="submitting"
          :aria-busy="submitting ? 'true' : undefined"
          @click="emit('create')"
        >
          {{ submitting ? '处理中…' : '新增字典类型' }}
        </button>
      </template>
    </div>

    <ul v-else class="dict-type-list" aria-label="字典类型列表">
      <li v-for="type in types" :key="type.dictTypeId">
        <button
          type="button"
          class="dict-type-item"
          :class="{ 'dict-type-item--selected': selectedTypeId === type.dictTypeId }"
          :aria-current="selectedTypeId === type.dictTypeId ? 'true' : undefined"
          @click="emit('select', type)"
        >
          <span class="dict-type-name">{{ type.dictName }}</span>
          <span class="dict-type-code">{{ type.dictCode }}</span>
          <span
            class="status-badge"
            :class="type.enableStatus === 'ENABLED' ? 'status-badge--enabled' : 'status-badge--disabled'"
          >
            {{ enableStatusLabel(type.enableStatus) }}
          </span>
        </button>
      </li>
    </ul>

    <footer class="pagination-bar" aria-label="字典类型分页">
      <button
        type="button"
        class="secondary-button"
        :disabled="loading || pageNum <= 1"
        @click="emit('page-change', pageNum - 1)"
      >
        上一页
      </button>
      <span class="page-indicator">第 {{ pageNum }} / {{ pageCount }} 页</span>
      <button
        type="button"
        class="secondary-button"
        :disabled="loading || pageNum >= pageCount"
        @click="emit('page-change', pageNum + 1)"
      >
        下一页
      </button>
      <label for="dictTypePageSize" class="page-size-label">每页条数</label>
      <select
        id="dictTypePageSize"
        class="filter-select"
        :value="pageSize"
        :disabled="loading"
        @change="onPageSizeChange"
      >
        <option :value="10">10</option>
        <option :value="20">20</option>
        <option :value="50">50</option>
        <option :value="100">100</option>
      </select>
    </footer>
  </section>
</template>

<style scoped lang="scss" src="./styles/DictManagementPage.scss"></style>
