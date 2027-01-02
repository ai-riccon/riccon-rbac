<script setup lang="ts">
import { computed, reactive, watch } from 'vue';

import type { DictItemItem, DictTypeItem } from '@/api/config-dict';
import type { DictItemFilters } from '@/stores/config-dict';
import DictItemTable from '@/views/config/dict/DictItemTable.vue';
import {
  DICT_ITEM_SORT_DESCRIPTION,
  DICT_NO_SELECTION_MESSAGE,
  enableStatusLabel,
} from '@/views/config/dict/configDictFormat';

defineOptions({ name: 'DictItemPanel' });

const props = defineProps<{
  selectedType: DictTypeItem | null;
  items: DictItemItem[];
  total: number;
  pageNum: number;
  pageSize: number;
  loading: boolean;
  errorMessage: string;
  filters: DictItemFilters;
  filterErrors: { itemLabel?: string; itemValue?: string };
  canCreate: boolean;
  canUpdate: boolean;
  canDelete: boolean;
  submitting: boolean;
  deleteTypeDisabledReason: string | null;
}>();

const emit = defineEmits<{
  'query-items': [filters: DictItemFilters];
  'clear-item-filters': [];
  'remove-item-filter': [field: 'itemLabel' | 'itemValue'];
  'page-change': [pageNum: number];
  'page-size-change': [pageSize: number];
  'create-item': [];
  'edit-type': [];
  'enable-type': [];
  'disable-type': [];
  'delete-type': [];
  'edit-item': [item: DictItemItem];
  'enable-item': [item: DictItemItem];
  'disable-item': [item: DictItemItem];
  'delete-item': [item: DictItemItem];
  retry: [];
}>();

const draft = reactive<DictItemFilters>({ ...props.filters });
watch(
  () => props.filters,
  (next) => {
    draft.itemLabel = next.itemLabel;
    draft.itemValue = next.itemValue;
  },
  { deep: true },
);

const hasItemFilters = computed(() => (
  props.filters.itemLabel.length > 0 || props.filters.itemValue.length > 0
));

function submitItems(): void {
  if (props.loading || !props.selectedType) {
    return;
  }
  emit('query-items', { itemLabel: draft.itemLabel, itemValue: draft.itemValue });
}
</script>

<template>
  <section class="dict-item-panel" aria-label="字典项维护区" :aria-busy="loading || submitting ? 'true' : undefined">
    <div
      v-if="!selectedType && loading"
      class="state-card skeleton-card"
      role="status"
      aria-busy="true"
      aria-label="正在加载字典项…"
    >
      <p class="sr-only">正在加载字典项…</p>
      <div v-for="row in 5" :key="row" class="skeleton-row" aria-hidden="true"></div>
    </div>
    <div v-else-if="!selectedType" class="state-card empty-selection">
      <p class="state-text">{{ DICT_NO_SELECTION_MESSAGE }}</p>
    </div>
    <template v-else>
      <header class="item-panel-header">
        <div class="item-type-summary">
          <h2 class="item-panel-title">{{ selectedType.dictName }}</h2>
          <span class="dict-type-code">{{ selectedType.dictCode }}</span>
          <span
            class="status-badge"
            :class="selectedType.enableStatus === 'ENABLED' ? 'status-badge--enabled' : 'status-badge--disabled'"
          >
            {{ enableStatusLabel(selectedType.enableStatus) }}
          </span>
        </div>
        <div class="item-type-actions">
          <button
            v-if="canUpdate"
            type="button"
            class="secondary-button"
            :disabled="submitting"
            :aria-busy="submitting ? 'true' : undefined"
            @click="emit('edit-type')"
          >
            {{ submitting ? '处理中…' : '编辑类型' }}
          </button>
          <button
            v-if="canUpdate && selectedType.enableStatus === 'ENABLED'"
            type="button"
            class="secondary-button"
            :disabled="submitting"
            :aria-busy="submitting ? 'true' : undefined"
            @click="emit('disable-type')"
          >
            {{ submitting ? '处理中…' : '停用类型' }}
          </button>
          <button
            v-if="canUpdate && selectedType.enableStatus === 'DISABLED'"
            type="button"
            class="secondary-button"
            :disabled="submitting"
            :aria-busy="submitting ? 'true' : undefined"
            @click="emit('enable-type')"
          >
            {{ submitting ? '处理中…' : '启用类型' }}
          </button>
          <button
            v-if="canDelete"
            type="button"
            class="danger-button"
            :disabled="submitting || deleteTypeDisabledReason !== null"
            :aria-busy="submitting ? 'true' : undefined"
            :aria-describedby="deleteTypeDisabledReason ? 'deleteTypeDisabledReason' : undefined"
            @click="emit('delete-type')"
          >
            {{ submitting ? '处理中…' : '删除类型' }}
          </button>
          <button
            v-if="canCreate"
            type="button"
            class="primary-button"
            :disabled="submitting"
            :aria-busy="submitting ? 'true' : undefined"
            @click="emit('create-item')"
          >
            {{ submitting ? '处理中…' : '新增字典项' }}
          </button>
        </div>
      </header>
      <p v-if="deleteTypeDisabledReason" id="deleteTypeDisabledReason" class="disabled-reason">
        {{ deleteTypeDisabledReason }}
      </p>

      <form class="item-filter-form" aria-label="字典项筛选条件" @submit.prevent="submitItems">
        <div class="filter-field">
          <label for="dictItemLabelFilter">标签</label>
          <input
            id="dictItemLabelFilter"
            v-model="draft.itemLabel"
            type="text"
            maxlength="128"
            placeholder="按标签包含筛选，最多 128 个字符"
            :disabled="loading"
            :aria-invalid="filterErrors.itemLabel ? 'true' : undefined"
          />
          <p v-if="filterErrors.itemLabel" class="field-error">{{ filterErrors.itemLabel }}</p>
        </div>
        <div class="filter-field">
          <label for="dictItemValueFilter">值</label>
          <input
            id="dictItemValueFilter"
            v-model="draft.itemValue"
            type="text"
            maxlength="100"
            placeholder="按值精确筛选，最多 100 个字符"
            :disabled="loading"
            :aria-invalid="filterErrors.itemValue ? 'true' : undefined"
          />
          <p v-if="filterErrors.itemValue" class="field-error">{{ filterErrors.itemValue }}</p>
        </div>
        <div class="filter-actions">
          <button type="button" class="primary-button" :disabled="loading" @click="submitItems">
            查询
          </button>
          <button
            type="button"
            class="secondary-button"
            :disabled="loading"
            @click="emit('clear-item-filters')"
          >
            清除全部筛选
          </button>
        </div>
      </form>

      <div class="item-toolbar">
        <span class="sort-description">{{ DICT_ITEM_SORT_DESCRIPTION }}</span>
        <span class="item-total">共 {{ total }} 条</span>
      </div>
      <div v-if="hasItemFilters" class="filter-chips" aria-label="已选字典项筛选条件">
        <span v-if="filters.itemLabel" class="filter-chip">
          标签包含：{{ filters.itemLabel }}
          <button
            type="button"
            aria-label="移除标签筛选"
            @click="emit('remove-item-filter', 'itemLabel')"
          >
            ×
          </button>
        </span>
        <span v-if="filters.itemValue" class="filter-chip">
          值：{{ filters.itemValue }}
          <button
            type="button"
            aria-label="移除值筛选"
            @click="emit('remove-item-filter', 'itemValue')"
          >
            ×
          </button>
        </span>
      </div>

      <DictItemTable
        :items="items"
        :total="total"
        :page-num="pageNum"
        :page-size="pageSize"
        :loading="loading"
        :error-message="errorMessage"
        :filters="filters"
        :can-create="canCreate"
        :can-update="canUpdate"
        :can-delete="canDelete"
        :submitting="submitting"
        @retry="emit('retry')"
        @clear-item-filters="emit('clear-item-filters')"
        @create-item="emit('create-item')"
        @page-change="emit('page-change', $event)"
        @page-size-change="emit('page-size-change', $event)"
        @edit-item="emit('edit-item', $event)"
        @enable-item="emit('enable-item', $event)"
        @disable-item="emit('disable-item', $event)"
        @delete-item="emit('delete-item', $event)"
      />
    </template>
  </section>
</template>

<style scoped lang="scss" src="./styles/DictManagementPage.scss"></style>
