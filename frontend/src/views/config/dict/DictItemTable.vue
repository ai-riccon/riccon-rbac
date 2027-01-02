<script setup lang="ts">
import { computed } from 'vue';

import type { DictItemItem } from '@/api/config-dict';
import type { DictItemFilters } from '@/stores/config-dict';
import {
  DICT_ITEM_RETRY_LABEL,
  enableStatusLabel,
} from '@/views/config/dict/configDictFormat';

defineOptions({ name: 'DictItemTable' });

const props = defineProps<{
  items: DictItemItem[];
  total: number;
  pageNum: number;
  pageSize: number;
  loading: boolean;
  errorMessage: string;
  filters: DictItemFilters;
  canCreate: boolean;
  canUpdate: boolean;
  canDelete: boolean;
  submitting: boolean;
}>();

const emit = defineEmits<{
  'clear-item-filters': [];
  'page-change': [pageNum: number];
  'page-size-change': [pageSize: number];
  'create-item': [];
  'edit-item': [item: DictItemItem];
  'enable-item': [item: DictItemItem];
  'disable-item': [item: DictItemItem];
  'delete-item': [item: DictItemItem];
  retry: [];
}>();

const hasItemFilters = computed(() => (
  props.filters.itemLabel.length > 0 || props.filters.itemValue.length > 0
));
const pageCount = computed(() => Math.max(1, Math.ceil(props.total / props.pageSize)));

function onPageSizeChange(event: Event): void {
  const value = Number((event.target as HTMLSelectElement | null)?.value ?? '20');
  emit('page-size-change', value);
}
</script>

<template>
  <div class="dict-item-table-area">
    <div v-if="errorMessage" class="item-error" role="alert">
      <p>{{ errorMessage }}</p>
      <button type="button" class="secondary-button" @click="emit('retry')">
        {{ DICT_ITEM_RETRY_LABEL }}
      </button>
    </div>
    <div
      v-else-if="loading && items.length === 0"
      class="state-card skeleton-card"
      role="status"
      aria-busy="true"
      aria-label="正在加载字典项…"
    >
      <p class="sr-only">正在加载字典项…</p>
      <div v-for="row in 5" :key="row" class="skeleton-row" aria-hidden="true"></div>
    </div>
    <div v-else-if="items.length === 0" class="state-card">
      <template v-if="hasItemFilters">
        <p class="state-title">没有符合筛选条件的字典项</p>
        <button type="button" class="secondary-button" @click="emit('clear-item-filters')">
          清除全部筛选
        </button>
      </template>
      <template v-else>
        <p class="state-title">该字典类型下暂无字典项</p>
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
      </template>
    </div>
    <table v-else class="dict-item-table">
      <caption class="sr-only">字典项列表</caption>
      <thead>
        <tr>
          <th scope="col">标签</th>
          <th scope="col">值</th>
          <th scope="col">显示顺序</th>
          <th scope="col">状态</th>
          <th scope="col">操作</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="item in items" :key="item.dictItemId">
          <td class="wrap-text">{{ item.itemLabel }}</td>
          <td class="mono-text">{{ item.itemValue }}</td>
          <td>{{ item.displayOrder }}</td>
          <td>
            <span
              class="status-badge"
              :class="item.enableStatus === 'ENABLED' ? 'status-badge--enabled' : 'status-badge--disabled'"
            >
              {{ enableStatusLabel(item.enableStatus) }}
            </span>
          </td>
          <td class="row-actions">
            <button
              v-if="canUpdate"
              type="button"
              class="text-button"
              :disabled="submitting"
              :aria-busy="submitting ? 'true' : undefined"
              @click="emit('edit-item', item)"
            >
              {{ submitting ? '处理中…' : '编辑' }}
            </button>
            <button
              v-if="canUpdate && item.enableStatus === 'ENABLED'"
              type="button"
              class="text-button"
              :disabled="submitting"
              :aria-busy="submitting ? 'true' : undefined"
              @click="emit('disable-item', item)"
            >
              {{ submitting ? '处理中…' : '停用' }}
            </button>
            <button
              v-if="canUpdate && item.enableStatus === 'DISABLED'"
              type="button"
              class="text-button"
              :disabled="submitting"
              :aria-busy="submitting ? 'true' : undefined"
              @click="emit('enable-item', item)"
            >
              {{ submitting ? '处理中…' : '启用' }}
            </button>
            <button
              v-if="canDelete"
              type="button"
              class="text-button text-button--danger"
              :disabled="submitting"
              :aria-busy="submitting ? 'true' : undefined"
              @click="emit('delete-item', item)"
            >
              {{ submitting ? '处理中…' : '删除' }}
            </button>
          </td>
        </tr>
      </tbody>
    </table>

    <footer class="pagination-bar" aria-label="字典项分页">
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
      <label for="dictItemPageSize" class="page-size-label">每页条数</label>
      <select
        id="dictItemPageSize"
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
  </div>
</template>

<style scoped lang="scss" src="./styles/DictManagementPage.scss"></style>
