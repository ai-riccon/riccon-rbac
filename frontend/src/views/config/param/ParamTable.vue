<script setup lang="ts">
import { computed } from 'vue';

import type { ParamItem } from '@/api/config-param';
import type { ParamFilters } from '@/stores/config-param';
import {
  PARAM_EMPTY_DESCRIPTION,
  PARAM_FILTER_EMPTY_TITLE,
  enableStatusLabel,
} from '@/views/config/param/configParamFormat';

defineOptions({ name: 'ParamTable' });

const props = defineProps<{
  params: ParamItem[];
  total: number;
  pageNum: number;
  pageSize: number;
  loading: boolean;
  errorMessage: string;
  filters: ParamFilters;
  canUpdate: boolean;
  canStatus: boolean;
  canDelete: boolean;
  submitting: boolean;
}>();

const emit = defineEmits<{
  retry: [];
  'clear-filters': [];
  'page-change': [pageNum: number];
  'page-size-change': [pageSize: number];
  edit: [param: ParamItem];
  enable: [param: ParamItem];
  disable: [param: ParamItem];
  delete: [param: ParamItem];
}>();

const hasFilters = computed(() => (
  props.filters.paramName.length > 0
  || props.filters.paramCode.length > 0
  || props.filters.enableStatus !== 'ALL'
));
const totalPages = computed(() => Math.max(1, Math.ceil(props.total / props.pageSize)));
const pageNumbers = computed(() => {
  const pages: number[] = [];
  for (let page = 1; page <= totalPages.value; page += 1) {
    pages.push(page);
  }
  return pages;
});

function changePageSize(event: Event): void {
  const value = Number((event.target as HTMLSelectElement).value);
  if (Number.isInteger(value) && value > 0) {
    emit('page-size-change', value);
  }
}
</script>

<template>
  <section class="param-data-section" aria-label="参数列表区">
    <div
      v-if="loading"
      class="state-card skeleton-card"
      role="status"
      aria-busy="true"
      aria-label="正在加载参数列表…"
    >
      <p class="sr-only">正在加载参数列表…</p>
      <div v-for="row in 6" :key="row" class="skeleton-row" aria-hidden="true"></div>
    </div>
    <div v-else-if="errorMessage" class="state-card param-error-card" role="alert">
      <p class="state-text">{{ errorMessage }}</p>
      <div class="state-actions">
        <button type="button" class="secondary-button" @click="emit('retry')">重试</button>
      </div>
    </div>
    <div v-else-if="params.length === 0" class="state-card empty-state">
      <template v-if="hasFilters">
        <p class="state-text">{{ PARAM_FILTER_EMPTY_TITLE }}</p>
        <button type="button" class="secondary-button" @click="emit('clear-filters')">清除全部筛选</button>
      </template>
      <template v-else>
        <p class="state-text">暂无参数</p>
        <p class="state-hint">{{ PARAM_EMPTY_DESCRIPTION }}</p>
      </template>
    </div>
    <template v-else>
      <div class="table-scroll">
        <table class="param-table">
          <caption class="sr-only">参数列表</caption>
          <thead>
            <tr>
              <th scope="col">参数</th>
              <th scope="col">参数值</th>
              <th scope="col">状态</th>
              <th scope="col">备注</th>
              <th scope="col">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="param in params" :key="param.paramId" class="param-row">
              <td>
                <span class="param-name">{{ param.paramName }}</span>
                <span class="param-code">{{ param.paramCode }}</span>
              </td>
              <td class="param-value">{{ param.paramValue }}</td>
              <td>
                <span
                  class="status-badge"
                  :class="param.enableStatus === 'ENABLED' ? 'status-badge--enabled' : 'status-badge--disabled'"
                >
                  <span aria-hidden="true">{{ param.enableStatus === 'ENABLED' ? '●' : '○' }}</span>
                  {{ enableStatusLabel(param.enableStatus) }}
                </span>
              </td>
              <td class="param-remark">{{ param.remark || '—' }}</td>
              <td>
                <div class="row-actions">
                  <button
                    v-if="canUpdate"
                    type="button"
                    class="text-button"
                    :disabled="submitting"
                    @click="emit('edit', param)"
                  >
                    编辑
                  </button>
                  <button
                    v-if="canStatus && param.enableStatus === 'ENABLED'"
                    type="button"
                    class="text-button"
                    :disabled="submitting"
                    :aria-busy="submitting ? 'true' : undefined"
                    @click="emit('disable', param)"
                  >
                    停用
                  </button>
                  <button
                    v-if="canStatus && param.enableStatus === 'DISABLED'"
                    type="button"
                    class="text-button"
                    :disabled="submitting"
                    :aria-busy="submitting ? 'true' : undefined"
                    @click="emit('enable', param)"
                  >
                    启用
                  </button>
                  <button
                    v-if="canDelete"
                    type="button"
                    class="text-button text-button--danger"
                    :disabled="submitting"
                    @click="emit('delete', param)"
                  >
                    删除
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <div class="pagination-bar">
        <span>共 {{ total }} 条</span>
        <span>第 {{ pageNum }} / {{ totalPages }} 页</span>
        <div class="page-buttons" aria-label="分页导航">
          <button
            type="button"
            class="secondary-button"
            :disabled="pageNum <= 1 || loading"
            @click="emit('page-change', pageNum - 1)"
          >
            上一页
          </button>
          <button
            v-for="page in pageNumbers"
            :key="page"
            type="button"
            class="page-number"
            :class="{ 'page-number--current': page === pageNum }"
            :aria-current="page === pageNum ? 'page' : undefined"
            :disabled="loading"
            @click="emit('page-change', page)"
          >
            {{ page }}
          </button>
          <button
            type="button"
            class="secondary-button"
            :disabled="pageNum >= totalPages || loading"
            @click="emit('page-change', pageNum + 1)"
          >
            下一页
          </button>
        </div>
        <label class="page-size-label" for="paramPageSize">每页条数</label>
        <select id="paramPageSize" :value="pageSize" :disabled="loading" @change="changePageSize">
          <option :value="10">10</option>
          <option :value="20">20</option>
          <option :value="50">50</option>
          <option :value="100">100</option>
        </select>
      </div>
    </template>
  </section>
</template>

<style scoped lang="scss" src="./styles/ParamManagementPage.scss"></style>
